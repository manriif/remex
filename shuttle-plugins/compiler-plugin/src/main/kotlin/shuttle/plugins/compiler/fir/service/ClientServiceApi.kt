package shuttle.plugins.compiler.fir.service

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.AnnotationSpec.UseSiteTarget
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.NOTHING
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.THROWABLE
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import com.squareup.kotlinpoet.joinToCode
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.name.ClassId
import shuttle.plugins.compiler.Shuttle

internal class ClientServiceApi(
    private val session: FirSession,
    private val clientService: ClassId,
    private val service: ServiceDescription
) {

    private val serviceName = clientService.className()

    private val provider =
        clientService.createNestedClassId(ClientServiceNames.provider).className()

    private val impl = clientService.createNestedClassId(ClientServiceNames.impl).className()
    private val scope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(STAR)

    private val asReference = MemberName(
        Shuttle.Client.Dsl.Reference.fqn.asString(),
        "asReference"
    )

    // The service API for regular code, and the DSL for programs in a dsl subpackage.
    // Apart, a fault property never conflicts with the fault class it is named after.
    fun files(): List<FileSpec> = listOf(api(), dsl())

    // The direct calls and the fault reconstructions the client service implements.
    private fun api(): FileSpec {
        val file = FileSpec.builder(
            clientService.packageFqName.asString(),
            "${clientService.shortClassName}Api"
        )

        service.functions.forEachIndexed { index, function ->
            file.addFunction(direct(function, index))
        }

        if (service.faults.any { !it.abstract }) {
            file.addType(reconstructions())
        }

        return file.build()
    }

    // The program functions, fault properties and throw factories.
    private fun dsl(): FileSpec {
        val file = FileSpec.builder(
            ClientServiceNames.dsl(clientService).asString(),
            "${clientService.shortClassName}Dsl"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(UseSiteTarget.FILE)
                .addMember("%S", "FunctionName").build()
        ).addAnnotation(
            AnnotationSpec.builder(ClassName("kotlin", "OptIn")).useSiteTarget(UseSiteTarget.FILE)
                .addMember("%T::class", Shuttle.Annotation.ShuttleGeneratedApi.classId.className())
                .build()
        )

        val programs = service.functions.flatMapIndexed { index, function ->
            programs(function, index)
        }

        val jvmNames = programs.jvmNames()
        val contexts = contexts(scoped = true)

        programs.forEach { file.addFunction(it.spec(contexts, jvmNames[it])) }

        service.faults.forEachIndexed { index, fault ->
            file.addProperty(fault(fault, index))
        }

        service.faults.forEachIndexed { index, fault ->
            throwable(fault, index)?.let(file::addFunction)
        }

        return file.build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Direct
    ///////////////////////////////////////////////////////////////////////////

    // fun ServiceContainer<out Provider>.name(input: Input): Invocation<Output>
    private fun direct(function: ServiceFunction, index: Int): FunSpec {
        val container = Shuttle.Client.Service.ServiceContainer.classId.className()
            .parameterizedBy(producerOf(provider))

        val output = Shuttle.Client.Invocable.invocation.className()
            .parameterizedBy(function.output.valueTypeName())

        val input = function.input.valueTypeNameOrNull()

        return FunSpec.builder(function.name.asString())
            .receiver(container)
            .apply { input?.let { addParameter(ClientServiceNames.input.asString(), it) } }
            .returns(output)
            .addStatement(
                "return %L.%N(%L)",
                implementation("services"),
                ClientServiceNames.property(function.name, index).asString(),
                if (input == null) "Unit" else ClientServiceNames.input.asString()
            )
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Programs
    ///////////////////////////////////////////////////////////////////////////

    // The program functions of a service function.
    // One takes the flattened inputs, the other the whole Import of a model.
    private fun programs(function: ServiceFunction, index: Int): List<ApiProgram> {
        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, index).asString()
        val returns = function.output.programOutput()

        fun program(
            receiver: ParameterSpec?,
            parameters: List<ParameterSpec>,
            argument: CodeBlock?
        ) = ApiProgram(
            name = name,
            receiver = receiver,
            parameters = parameters,
            returns = returns,
            body = programBody(property, argument, function.output, receiverLabel = name)
        )

        return when (val input = function.input) {
            ServiceType.None -> listOf(program(null, emptyList(), null))

            is ServiceType.Builtin -> listOf(
                program(
                    ParameterSpec.unnamed(input.primitive.className()),
                    emptyList(),
                    CodeBlock.of("this@%N", name)
                )
            )

            is ServiceType.Model -> {
                val fields = fields(input.import)
                val import = input.import.className()

                val whole = program(
                    null,
                    listOf(ParameterSpec(ClientServiceNames.input.asString(), import)),
                    CodeBlock.of("%N", ClientServiceNames.input.asString())
                )

                if (fields == null) {
                    return listOf(whole)
                }

                val hasReceiver = fields.isNotEmpty() && input.hasReceiver()
                val receiver = fields.firstOrNull()?.takeIf { hasReceiver }
                val parameters = if (hasReceiver) fields.drop(1) else fields

                val arguments = listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }) +
                        parameters.map { CodeBlock.of("%N", it) }

                val flattened = program(
                    receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
                    parameters = parameters,
                    argument = CodeBlock.of("%T(%L)", import, arguments.joinToCode())
                )

                listOf(flattened, whole)
            }
        }
    }

    // with(scope) { service.name$index(argument).asReference() }
    private fun programBody(
        property: String,
        argument: CodeBlock?,
        output: ServiceType,
        receiverLabel: String
    ): CodeBlock {
        val call = CodeBlock.of(
            "%L.%N(%L)",
            implementation(ClientServiceNames.providerContext.asString()),
            property,
            argument ?: ""
        )

        val converted =
            if (output is ServiceType.Builtin) CodeBlock.of("%L.%M()", call, asReference) else call

        val returns = if (output == ServiceType.None) "" else "return "

        return CodeBlock.of(
            "%Lwith(%N) { %L }\n",
            returns,
            ClientServiceNames.scopeContext.asString(),
            converted
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // context(provider: Provider) val Fault: Catchable<Model, Model.Export>
    // Named like the fault class. In an expression, a property wins over the class companion.
    private fun fault(fault: ServiceFault, index: Int): PropertySpec {
        val getter = FunSpec.getterBuilder()
            .addStatement(
                "return %L.%N",
                implementation(ClientServiceNames.providerContext.asString()),
                ClientServiceNames.property(fault.name, index).asString()
            )
            .build()

        return PropertySpec.builder(fault.model.shortClassName.asString(), catchable(fault))
            .contextParameters(contexts(scoped = false))
            .getter(getter)
            .build()
    }

    // context(provider: Provider, scope: BlockScope<*>)
    // fun Fault(fields, cause = null): ThrowableReference<Model.Export>
    // or, without fields, fun Throw(fault: Catchable<Model, Model.Export>, cause = null): Nothing
    private fun throwable(fault: ServiceFault, index: Int): FunSpec? {
        if (fault.abstract) {
            return null
        }

        val export = ServiceType.model(fault.model, session).export
        val fields = fields(export) ?: return null

        val throwable = Shuttle.Client.Dsl.Reference.throwable.className()

        val cause = ParameterSpec.builder(
            ClientServiceNames.cause.asString(),
            throwable.parameterizedBy(STAR).copy(nullable = true)
        ).defaultValue("null")
            .build()

        // The Export is named in full, the fault property would shadow its class.
        val exportName = export.asSingleFqName().asString()

        val call = CodeBlock.of(
            "%L.%N(%L(%L), %N)",
            implementation(ClientServiceNames.providerContext.asString()),
            ClientServiceNames.property(fault.name, index).asString(),
            exportName,
            fields.map { CodeBlock.of("%N", it) }.joinToCode(),
            cause
        )

        val scope = ClientServiceNames.scopeContext.asString()

        // Without fields, Fault() would call the model constructor, so Throw takes the fault.
        // The JVM name tells apart the overloads of one service.
        if (fields.isEmpty()) {
            val jvmName = AnnotationSpec.builder(JvmName::class)
                .addMember("%S", "${ClientServiceNames.throwFunction}${fault.model.shortClassName}")
                .build()

            return FunSpec.builder(ClientServiceNames.throwFunction.asString())
                .addAnnotation(jvmName)
                .contextParameters(contexts(scoped = true))
                .addParameter(ClientServiceNames.fault.asString(), catchable(fault))
                .addParameter(cause)
                .returns(NOTHING)
                .addCode(
                    "with(%N) { %N(%N(%L(), %N)) }\n",
                    scope,
                    ClientServiceNames.throwFunction.asString(),
                    ClientServiceNames.fault.asString(),
                    exportName,
                    cause
                )
                .build()
        }

        return FunSpec.builder(fault.model.shortClassName.asString())
            .contextParameters(contexts(scoped = true))
            .addParameters(fields)
            .addParameter(cause)
            .returns(throwable.parameterizedBy(export.className()))
            .addCode("return with(%N) { %L }\n", scope, call)
            .build()
    }

    // interface ServiceFaults { fun fault(model: Model, cause: Throwable?): Throwable }
    private fun reconstructions(): TypeSpec {
        val reconstructions = service.faults.filter { !it.abstract }.map { fault ->
            FunSpec.builder(fault.name.asString())
                .addModifiers(KModifier.ABSTRACT)
                .addParameter(ClientServiceNames.model.asString(), fault.model.className())
                .addParameter(ClientServiceNames.cause.asString(), THROWABLE.copy(nullable = true))
                .returns(THROWABLE)
                .build()
        }

        val name = ClientServiceNames.faults(clientService).shortClassName.asString()

        return TypeSpec.interfaceBuilder(name)
            .addFunctions(reconstructions)
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun contexts(scoped: Boolean): List<ContextParameter> = listOfNotNull(
        ContextParameter(ClientServiceNames.providerContext.asString(), provider),
        ContextParameter(ClientServiceNames.scopeContext.asString(), scope).takeIf { scoped }
    )

    // (provider[Service] as Service.Impl)
    private fun implementation(source: String): CodeBlock =
        CodeBlock.of("(%N[%T] as %T)", source, serviceName, impl)

    // The constructor parameters of a twin, or null when they cannot be read.
    private fun fields(twin: ClassId): List<ParameterSpec>? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(twin) as? FirClassSymbol<*>
            ?: return null

        val constructor = symbol.primaryConstructorIfAny(session) ?: return null

        return constructor.valueParameterSymbols.map { parameter ->
            ParameterSpec(parameter.name.asString(), parameter.resolvedReturnType.typeName(session))
        }
    }

    // ConcreteCatchable<Model, Model.Export>, or Catchable when abstract
    private fun catchable(fault: ServiceFault): TypeName {
        val model = ServiceType.model(fault.model, session)

        return fault.catchable().className()
            .parameterizedBy(model.model.className(), model.export.className())
    }

    private fun ServiceType.Model.hasReceiver(): Boolean =
        session.symbolProvider.getClassLikeSymbolByClassId(model)
            ?.hasAnnotation(Shuttle.Annotation.Receiver.classId, session) == true
}
