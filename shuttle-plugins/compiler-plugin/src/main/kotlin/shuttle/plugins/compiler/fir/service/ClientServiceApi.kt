package shuttle.plugins.compiler.fir.service

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.AnnotationSpec.UseSiteTarget
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.THROWABLE
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.WildcardTypeName.Companion.consumerOf
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.plugins.compiler.Shuttle
import java.io.File

// Where the generated API is written, and the source roots whose client services get one.
internal class ApiGeneration(val output: File, val sources: List<File>)

// Runs once declarations are resolved.
// So it also works while user code calls an API not generated yet.
internal class ClientServiceApiExtension(session: FirSession, generation: ApiGeneration) :
    FirAdditionalCheckersExtension(session) {

    private val writer = ClientServiceApiWriter(generation)

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> =
            setOf(writer)
    }
}

private class ClientServiceApiWriter(private val generation: ApiGeneration) :
    FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Shuttle.Annotation.ClientService.classId, session)) {
            return
        }

        val path = context.containingFile?.path?.let(::File) ?: return

        if (generation.sources.none { path.startsWith(it) }) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return
        ClientServiceApi(session, declaration.symbol.classId, service).file()
            .writeTo(generation.output)
    }
}

///////////////////////////////////////////////////////////////////////////
// API
///////////////////////////////////////////////////////////////////////////

private class ClientServiceApi(
    private val session: FirSession,
    private val clientService: ClassId,
    private val service: ServiceDescription
) {

    private val serviceName = clientService.className()
    private val provider =
        clientService.createNestedClassId(ClientServiceNames.provider).className()
    private val impl = clientService.createNestedClassId(ClientServiceNames.impl).className()
    private val scope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(STAR)

    fun file(): FileSpec {
        val file = FileSpec.builder(
            clientService.packageFqName.asString(),
            "${clientService.shortClassName}Api"
        )
            .addAnnotation(
                AnnotationSpec.builder(Suppress::class).useSiteTarget(UseSiteTarget.FILE)
                    .addMember("%S", "FunctionName").build()
            )

        val programs =
            service.functions.flatMapIndexed { index, function -> programs(function, index) }
        val programJvmNames = jvmNames(programs)

        service.functions.forEachIndexed { index, function ->
            file.addFunction(
                direct(
                    function,
                    index
                )
            )
        }
        programs.forEach { program -> file.addFunction(program.spec(programJvmNames[program])) }
        service.faults.forEachIndexed { index, fault -> file.addProperty(fault(fault, index)) }
        service.faults.forEachIndexed { index, fault ->
            throwable(
                fault,
                index
            )?.let(file::addFunction)
        }

        if (service.faults.isNotEmpty()) {
            file.addType(reconstructions())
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

        val output =
            Shuttle.Client.Invocable.invocation.className().parameterizedBy(function.output.value())
        val input = function.input.valueOrNull()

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

    // A program function before its JVM name is known, which overloads with the same erasure need.
    private inner class Program(
        val name: String,
        val receiver: ParameterSpec?,
        val parameters: List<ParameterSpec>,
        val returns: TypeName,
        val body: CodeBlock
    ) {

        val erasure: String
            get() = (listOfNotNull(receiver) + parameters).joinToString(
                prefix = "$name(",
                postfix = ")"
            ) { it.type.erased() }

        fun spec(jvmName: String?): FunSpec = FunSpec.builder(name)
            .contextParameters(contexts(scoped = true))
            .apply {
                jvmName?.let {
                    addAnnotation(
                        AnnotationSpec.builder(JvmName::class).addMember("%S", it).build()
                    )
                }
                receiver?.let { receiver(it.type) }
            }
            .addParameters(parameters)
            .returns(returns)
            .addCode(body)
            .build()
    }

    // The program functions of a service function.
    // One takes the flattened inputs, the other the whole Import of a model.
    private fun programs(function: ServiceFunction, index: Int): List<Program> {
        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, index).asString()
        val returns = function.output.programOutput()

        fun program(
            receiver: ParameterSpec?,
            parameters: List<ParameterSpec>,
            argument: CodeBlock?
        ) =
            Program(
                name,
                receiver,
                parameters,
                returns,
                programBody(property, argument, function.output, receiverLabel = name)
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
            if (output is ServiceType.Builtin) CodeBlock.of("%L.asReference()", call) else call
        val returns = if (output == ServiceType.None) "" else "return "

        return CodeBlock.of(
            "%Lwith(%N) { %L }\n",
            returns,
            ClientServiceNames.scopeContext.asString(),
            converted
        )
    }

    // A JVM name for each program function that shares its erasure with another one.
    private fun jvmNames(programs: List<Program>): Map<Program, String> =
        programs.groupBy { it.erasure }.values
            .filter { it.size > 1 }
            .flatMap { clashing ->
                clashing.mapIndexed { index, program -> program to "${program.name}$$index" }
            }
            .toMap()

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // context(provider: Provider) val Fault: Catchable<Model, Model.Export>
    private fun fault(fault: ServiceFault, index: Int): PropertySpec {
        val model = ServiceType.model(fault.model, session)
        val type = Shuttle.Client.Fault.catchable.className()
            .parameterizedBy(model.model.className(), model.export.className())

        val getter = FunSpec.getterBuilder()
            .addStatement(
                "return %L.%N",
                implementation(ClientServiceNames.providerContext.asString()),
                ClientServiceNames.property(fault.name, index).asString()
            )
            .build()

        return PropertySpec.builder(ClientServiceNames.program(fault.name).asString(), type)
            .contextParameters(contexts(scoped = false))
            .getter(getter)
            .build()
    }

    // context(provider: Provider, scope: BlockScope<*>)
    // fun Fault(fields, cause = null): ThrowableReference<Model.Export>
    private fun throwable(fault: ServiceFault, index: Int): FunSpec? {
        val export = ServiceType.model(fault.model, session).export
        val fields = fields(export) ?: return null

        val throwable = Shuttle.Client.Dsl.Reference.throwable.className()

        val cause = ParameterSpec.builder(
            ClientServiceNames.cause.asString(),
            throwable.parameterizedBy(STAR).copy(nullable = true)
        ).defaultValue("null")
            .build()

        val call = CodeBlock.of(
            "%L.%N(%T(%L), %N)",
            implementation(ClientServiceNames.providerContext.asString()),
            ClientServiceNames.property(fault.name, index).asString(),
            export.className(),
            fields.map { CodeBlock.of("%N", it) }.joinToCode(),
            cause
        )

        return FunSpec.builder(ClientServiceNames.program(fault.name).asString())
            .contextParameters(contexts(scoped = true))
            .addParameters(fields)
            .addParameter(cause)
            .returns(throwable.parameterizedBy(export.className()))
            .addCode("return with(%N) { %L }\n", ClientServiceNames.scopeContext.asString(), call)
            .build()
    }

    // interface ServiceFaults { fun fault(model: Model, cause: Throwable?): Throwable }
    private fun reconstructions(): TypeSpec {
        val reconstructions = service.faults.map { fault ->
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
            ParameterSpec(parameter.name.asString(), parameter.resolvedReturnType.typeName())
        }
    }

    private fun ServiceType.Model.hasReceiver(): Boolean =
        session.symbolProvider.getClassLikeSymbolByClassId(model)
            ?.hasAnnotation(Shuttle.Annotation.Receiver.classId, session) == true

    private fun ConeKotlinType.typeName(): TypeName {
        val type = fullyExpandedType(session) as ConeClassLikeType
        val className = type.lookupTag.classId.className()

        val arguments = type.typeArguments.map { argument ->
            when (argument) {
                is ConeStarProjection -> STAR
                is ConeKotlinTypeProjectionOut -> producerOf(argument.type.typeName())
                is ConeKotlinTypeProjectionIn -> consumerOf(argument.type.typeName())
                else -> argument.type!!.typeName()
            }
        }

        val name = if (arguments.isEmpty()) className else className.parameterizedBy(arguments)
        return name.copy(nullable = type.isMarkedNullable)
    }
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

private fun ClassId.className(): ClassName =
    ClassName(packageFqName.asString(), relativeClassName.pathSegments().map(Name::asString))

private fun ServiceType.valueOrNull(): TypeName? = when (this) {
    ServiceType.None -> null
    is ServiceType.Builtin -> value.className()
    is ServiceType.Model -> model.className()
}

private fun ServiceType.value(): TypeName = valueOrNull() ?: UNIT

// A builtin output is returned as its reference, a model output as its Export.
private fun ServiceType.programOutput(): TypeName = when (this) {
    ServiceType.None -> UNIT
    is ServiceType.Builtin -> reference.className()
    is ServiceType.Model -> export.className()
}

private fun TypeName.erased(): String = when (this) {
    is ClassName -> canonicalName
    is ParameterizedTypeName -> rawType.canonicalName
    else -> toString()
}

private fun List<CodeBlock>.joinToCode(): CodeBlock = CodeBlock.builder().apply {
    forEachIndexed { index, block ->
        if (index > 0) add(", ")
        add(block)
    }
}.build()
