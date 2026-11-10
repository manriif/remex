package shuttle.compiler.fir.service

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.NOTHING
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeAliasSpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.joinToCode
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import kotlin.reflect.KClass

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

    // The return type of the program side of inline functions.
    private val returnType = TypeVariableName("R")

    private val inlineScope = Shuttle.Client.BlockScope.classId.className()
        .parameterizedBy(returnType)

    // The service API for regular code, and the DSL for programs in a dsl subpackage.
    // Apart, a fault property never conflicts with the fault class it is named after.
    // The inline functions the client service writes get their own interface.
    fun files(): List<FileSpec> = listOfNotNull(api(), dsl(), inlines())

    // The direct calls. A function called on an object, like Instant.parse, is only called by
    // programs: a container has no object to call it on. Neither is a function passing a handle,
    // which never leaves the server.
    private fun api(): FileSpec {
        val file = FileSpec.builder(
            clientService.packageFqName.asString(),
            "${clientService.shortClassName}Api"
        )

        service.functions.forEachIndexed { index, function ->
            val handled = listOf(function.input, function.output).any { it.holdsHandle(session) }

            if (function.objectReceiver == null && !handled) {
                file.addFunction(direct(function, index))
            }
        }

        return file.build()
    }

    // The program functions, fault properties and throw factories.
    private fun dsl(): FileSpec {
        val file = FileSpec.builder(
            ClientServiceNames.dsl(clientService).asString(),
            "${clientService.shortClassName}Dsl"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(FILE)
                .addMember("%S", "FunctionName").build()
        ).addAnnotation(
            AnnotationSpec.builder(ClassName("kotlin", "OptIn")).useSiteTarget(FILE)
                .addMember("%T::class", Shuttle.Annotation.ShuttleGeneratedApi.classId.className())
                .build()
        )

        val functionPrograms = service.functions.flatMapIndexed { index, function ->
            programs(function, index)
        }

        val programs = functionPrograms + service.inlines.mapNotNull(::inline)

        val jvmNames = programs.jvmNames()
        val contexts = contexts(scoped = true)

        programs.forEach { it.addTo(file, contexts, jvmNames[it]) }

        service.faults.forEachIndexed { index, fault ->
            file.addProperty(fault(fault, index))
        }

        service.faults.forEachIndexed { index, fault ->
            throwable(fault, index)?.let(file::addFunction)
        }

        service.declaredComposites.forEach { (type, mapper) ->
            val reference = compositeReference(type)

            val aliased = ServiceType.Composite(type, mapper).programOutput()
            file.addTypeAlias(TypeAliasSpec.builder(reference.simpleName, aliased).build())

            literals(type, mapper, reference).forEach(file::addFunction)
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
    // A model input is flattened into the fields of its Import.
    // An extension takes the first field as receiver, an object input is only the receiver.
    // A function called on an object, a factory on its composite's companion included, takes
    // every input as a parameter.
    private fun programs(function: ServiceFunction, index: Int): List<ApiProgram> {
        if (function.operator) {
            return operatorPrograms(function, index)
        }

        if (function.flow) {
            return flowPrograms(function, index)
        }

        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, index).asString()
        val returns = function.output.programOutput()
        val self = CodeBlock.of("this@%N", name)

        fun program(
            receiver: ParameterSpec?,
            parameters: List<ParameterSpec>,
            argument: CodeBlock?
        ) = ApiProgram(
            name = name,
            receiver = receiver,
            parameters = parameters,
            returns = returns,
            body = programBody(property, argument, function.output),
            property = function.kind == FunctionKind.Property && receiver != null
        )

        val objectReceiver = function.objectReceiver

        if (objectReceiver != null) {
            val receiver = ParameterSpec.unnamed(objectReceiver.className())
            return parameterPrograms(function.input, receiver, ::program)
        }

        // A regular function takes its input as a parameter, like sqrt(value).
        if (function.kind == FunctionKind.Regular && function.input !is Model) {
            return parameterPrograms(function.input, receiver = null, ::program)
        }

        return when (val input = function.input) {
            None -> listOf(program(null, emptyList(), null))

            is Builtin -> listOf(
                program(ParameterSpec.unnamed(input.reference.className()), emptyList(), self)
            )

            is Resource -> listOf(
                program(ParameterSpec.unnamed(input.reference()), emptyList(), self)
            )

            is Handle -> listOf(
                program(ParameterSpec.unnamed(input.reference()), emptyList(), self)
            )

            is Composite -> listOf(
                program(ParameterSpec.unnamed(input.reference()), emptyList(), self)
            )

            is Model if function.kind == FunctionKind.Property -> listOf(
                program(ParameterSpec.unnamed(input.import.className()), emptyList(), self)
            )

            is Model -> {
                val fields = fields(input.import) ?: return emptyList()
                val import = input.import.className()

                val extension = function.kind == FunctionKind.Extension
                val receiver = fields.firstOrNull()?.takeIf { extension }
                val parameters = if (receiver != null) fields.drop(1) else fields

                val arguments = listOfNotNull(receiver?.let { self }) +
                        parameters.map(::argument)

                val flattened = program(
                    receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
                    parameters = parameters,
                    argument = CodeBlock.of("%T(%L)", import, arguments.joinToCode())
                )

                listOf(flattened)
            }
        }
    }

    // Every input is a parameter, the object is only the receiver, like Instant.Parse(text).
    // Without an object, the function is top-level, like Sqrt(value).
    private fun parameterPrograms(
        input: ServiceType,
        receiver: ParameterSpec?,
        program: (ParameterSpec?, List<ParameterSpec>, CodeBlock?) -> ApiProgram
    ): List<ApiProgram> {
        val value = ClientServiceNames.value.asString()

        fun single(type: TypeName) = listOf(
            program(receiver, listOf(ParameterSpec(value, type)), CodeBlock.of("%N", value))
        )

        return when (input) {
            None -> listOf(program(receiver, emptyList(), null))
            is Builtin -> single(input.reference.className())
            is Resource -> single(input.reference())
            is Handle -> single(input.reference())
            is Composite -> single(input.reference())
            is Model -> {
                val import = input.import.className()
                val fields = fields(input.import) ?: return emptyList()
                val arguments = fields.map(::argument).joinToCode()

                listOf(program(receiver, fields, CodeBlock.of("%T(%L)", import, arguments)))
            }
        }
    }

    // Operators keep their Kotlin name. Programs compare references, not Kotlin values, so
    // compareTo gives CompareTo and the infix comparisons, and contains an infix Contains.
    private fun operatorPrograms(function: ServiceFunction, index: Int): List<ApiProgram> {
        val property = ClientServiceNames.property(function.name, index).asString()

        fun program(name: String, modifier: KModifier?, comparison: String? = null): ApiProgram? {
            val call = extensionCall(function.input, name) ?: return null
            val boolean = Shuttle.Reference.boolean.className()

            return ApiProgram(
                name = name,
                receiver = ParameterSpec.unnamed(call.receiver),
                parameters = call.parameters,
                returns = if (comparison == null) function.output.programOutput() else boolean,
                body = programBody(property, call.argument, function.output, comparison),
                modifiers = listOfNotNull(modifier)
            )
        }

        return when (val name = function.name.asString()) {
            "compareTo" -> {
                val comparisons = Comparisons.map { program(it, KModifier.INFIX, comparison = it) }
                listOfNotNull(program("CompareTo", null)) + comparisons.filterNotNull()
            }

            "contains" -> listOfNotNull(program("Contains", KModifier.INFIX))
            else -> listOfNotNull(program(name, KModifier.OPERATOR))
        }
    }

    // The receiver, parameters and input of a program called on its input, or on the first
    // field of its input model.
    private fun extensionCall(input: ServiceType, name: String): ExtensionCall? {
        val self = CodeBlock.of("this@%N", name)

        return when (input) {
            None -> null
            is Builtin -> ExtensionCall(input.reference.className(), emptyList(), self)
            is Resource -> ExtensionCall(input.reference(), emptyList(), self)
            is Handle -> ExtensionCall(input.reference(), emptyList(), self)
            is Composite -> ExtensionCall(input.reference(), emptyList(), self)
            is Model -> {
                val fields = fields(input.import)?.takeIf { it.isNotEmpty() } ?: return null
                val parameters = fields.drop(1)
                val arguments = listOf(self) + parameters.map(::argument)
                val import = input.import.className()

                ExtensionCall(
                    receiver = fields.first().type,
                    parameters = parameters,
                    argument = CodeBlock.of("%T(%L)", import, arguments.joinToCode())
                )
            }
        }
    }

    // Produce(adapter) { collector -> service.name$index(Import(fields, collector)) }
    // The collector is the last field of the input model, so programs never pass it.
    private fun flowPrograms(function: ServiceFunction, index: Int): List<ApiProgram> {
        val input = function.input as? Model ?: return emptyList()
        val fields = fields(input.import) ?: return emptyList()
        val collector = fields.lastOrNull() ?: return emptyList()

        val element = (collector.type as? ParameterizedTypeName)?.typeArguments?.singleOrNull()
        val builtin = Shuttle.Reference.builtins.indexOfFirst { it.className() == element }

        if (element == null || builtin < 0) {
            return emptyList()
        }

        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, index).asString()

        val receiver = fields.first().takeIf { function.kind == FunctionKind.Extension }
        val parameters = fields.dropLast(1).drop(if (receiver != null) 1 else 0)

        val arguments = listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }) +
                (parameters + collector).map(::argument)

        val call = CodeBlock.of(
            "%L.%N(%T(%L))",
            implementation(ClientServiceNames.providerContext.asString()),
            property,
            input.import.className(),
            arguments.joinToCode()
        )

        // The reference adapter of the builtin, so the flow gives references.
        val adapters = Shuttle.Client.Adapter.fqn.asString()

        val value = KotlinBuiltins[builtin]

        // A ByteArray has no companion to extend.
        val adapter = if (element == Shuttle.Reference.byteArray.className()) {
            CodeBlock.of("%M", MemberName(adapters, "ByteArrayAdapter"))
        } else {
            CodeBlock.of("%T.%M", value.className(), MemberName(adapters, "adapter"))
        }

        val body = CodeBlock.of(
            "return with(%N) { Produce(%L) { %N -> %L } }\n",
            ClientServiceNames.scopeContext.asString(),
            adapter,
            collector,
            call
        )

        val flow = Shuttle.Reference.flow.className()
        val reference = Shuttle.Reference.builtins[builtin].className()

        val program = ApiProgram(
            name = name,
            receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = parameters,
            returns = flow.parameterizedBy(reference),
            body = body
        )

        return listOf(program)
    }

    // with(scope) { service.name$index(argument) }
    // A comparison compares the result of compareTo with 0, like LessThan(Literal(0)).
    private fun programBody(
        property: String,
        argument: CodeBlock?,
        output: ServiceType,
        comparison: String? = null
    ): CodeBlock {
        val call = CodeBlock.of(
            "%L.%N(%L)",
            implementation(ClientServiceNames.providerContext.asString()),
            property,
            argument ?: ""
        )

        val compared = if (comparison == null) {
            call
        } else {
            CodeBlock.of("%L.%N(Literal(0))", call, comparison)
        }

        val returns = if (output == None) "" else "return "

        return CodeBlock.of(
            "%Lwith(%N) { %L }\n",
            returns,
            ClientServiceNames.scopeContext.asString(),
            compared
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Inline functions
    ///////////////////////////////////////////////////////////////////////////

    // A nullable builtin parameter takes any optional, so Null fits it, and passes its reference
    // on, like optionalField(value, BuiltinAdapters.NullableInt). Any other passes as it is.
    private fun widened(
        parameter: ParameterSpec,
        value: InlineValue
    ): Pair<ParameterSpec, CodeBlock> {
        val builtin = value.type as? Builtin

        if (!value.nullable || builtin == null) {
            return parameter to CodeBlock.of("%N", parameter)
        }

        val optional = Shuttle.Reference.optional.className()
        val type = optional.parameterizedBy(builtin.reference.className())
        val adapters = Shuttle.Reference.BuiltinAdapters.classId.className()
        val adapter = CodeBlock.of("%T.Nullable%L", adapters, builtin.value.shortClassName)
        val optionalField = Shuttle.Client.Adapter.optionalField

        val argument = CodeBlock.of(
            "%M(%N, %L)",
            MemberName(optionalField.packageName.asString(), optionalField.callableName.asString()),
            parameter,
            adapter
        )

        return ParameterSpec(parameter.name, type) to argument
    }

    // context(provider: Provider, scope: BlockScope<R>)
    // fun <R> Receiver.Name(parameters, lambdas): Output = with(provider[Service]) { scope.name() }
    private fun inline(inline: ServiceInline): ApiProgram? {
        val name = ClientServiceNames.program(inline.name).asString()
        val parameters = inline.input.inlineParameters(service, session) ?: return null
        val values = inline.input.inlineValues(service, session) ?: return null
        val returns = inline.output.inlineReference() ?: return null
        val lambdas = inline.lambdas.map { lambda(it) ?: return null }

        val receiver = parameters.firstOrNull()?.takeIf { inline.extension }

        if (inline.extension && receiver == null) {
            return null
        }

        val given = parameters.zip(values, ::widened).drop(if (receiver != null) 1 else 0)

        val rest = given.map { it.first } + lambdas

        val arguments = listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }) +
                given.map { it.second } + lambdas.map { CodeBlock.of("%N", it) }

        val call = CodeBlock.of(
            "%N.%N(%L)",
            ClientServiceNames.scopeContext.asString(),
            inline.name.asString(),
            arguments.joinToCode()
        )

        val body = CodeBlock.of(
            "%Lwith(%N[%T]) { %L }\n",
            if (inline.output == None) "" else "return ",
            ClientServiceNames.providerContext.asString(),
            serviceName,
            call
        )

        return ApiProgram(
            name = name,
            receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = rest,
            returns = returns,
            body = body,
            typeVariables = typeVariables(inline),
            contexts = listOf(
                ContextParameter(ClientServiceNames.providerContext.asString(), provider),
                ContextParameter(ClientServiceNames.scopeContext.asString(), inlineScope)
            )
        )
    }

    // interface ServiceInlines { context(provider: Provider) fun <R> BlockScope<R>.name() }
    // Internal like an internal client service. Null without inline functions.
    private fun inlines(): FileSpec? {
        if (service.inlines.isEmpty()) {
            return null
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(clientService)
        val internal = symbol?.resolvedStatus?.visibility == Visibilities.Internal
        val inlines = ClientServiceNames.inlines(clientService)

        val type = TypeSpec.interfaceBuilder(inlines.className())
            .apply { if (internal) addModifiers(KModifier.INTERNAL) }
            .addFunctions(service.inlines.mapNotNull(::member))
            .build()

        return FileSpec.builder(inlines.packageFqName.asString(), inlines.shortClassName.asString())
            .addType(type)
            .build()
    }

    // The function the client service overrides, called on the scope of the program.
    private fun member(inline: ServiceInline): FunSpec? {
        val parameters = inline.input.inlineParameters(service, session) ?: return null
        val returns = inline.output.inlineReference() ?: return null
        val lambdas = inline.lambdas.map { lambda(it) ?: return null }

        return FunSpec.builder(inline.name.asString())
            .addModifiers(KModifier.ABSTRACT)
            .contextParameters(
                listOf(ContextParameter(ClientServiceNames.providerContext.asString(), provider))
            )
            .addTypeVariables(typeVariables(inline))
            .receiver(inlineScope)
            .addParameters(parameters + lambdas)
            .returns(returns)
            .build()
    }

    // <R>, then <T> when the function uses AnyValue.
    private fun typeVariables(inline: ServiceInline): List<TypeVariableName> =
        listOfNotNull(returnType, GenericType.takeIf { inline.isGeneric(service, session) })

    // name: @BlockDsl BlockScope<R>.(parameters) -> Output
    // The fields of a model input name the lambda parameters.
    private fun lambda(lambda: ServiceLambda): ParameterSpec? {
        val parameters = lambda.input.inlineParameters(service, session) ?: return null
        val returns = lambda.output.inlineReference() ?: return null

        val named = if (lambda.input is Model) {
            parameters
        } else {
            parameters.map { ParameterSpec.unnamed(it.type) }
        }

        val dsl = AnnotationSpec.builder(Shuttle.Client.BlockDsl.classId.className()).build()

        val type = LambdaTypeName.get(inlineScope, named, returns)
            .copy(annotations = listOf(dsl))

        return ParameterSpec(lambda.name.asString(), type)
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

    ///////////////////////////////////////////////////////////////////////////
    // Composites
    ///////////////////////////////////////////////////////////////////////////

    // StatusReference, the reference of a composite in programs.
    private fun compositeReference(type: ClassId): ClassName = ClassName(
        ClientServiceNames.dsl(clientService).asString(),
        "${type.shortClassName}Reference"
    )

    // context(scope: LiteralScope) fun Literal(value: Type): TypeReference
    // context(scope: LiteralScope) fun Literal(value: Type?): OptionalReference<TypeReference>
    // The JVM name tells the nullable one apart. Empty when the mapper transfer cannot be read.
    private fun literals(type: ClassId, mapper: ClassId, reference: ClassName): List<FunSpec> {
        val transfer = mapper.mapperTransfer(session) ?: return emptyList()

        val adapters = Shuttle.Reference.BuiltinAdapters.classId.className()

        val adapter = if (transfer in KotlinBuiltins) {
            CodeBlock.of("%T.%N", adapters, transfer.shortClassName.asString())
        } else {
            CodeBlock.of("%T", transfer.className())
        }

        val value = ClientServiceNames.value.asString()
        val scope = ClientServiceNames.scopeContext.asString()
        val literalScope = Shuttle.Client.LiteralScope.classId.className()

        fun literal(nullable: Boolean, returns: TypeName, factory: String) =
            FunSpec.builder("Literal")
                .contextParameters(listOf(ContextParameter(scope, literalScope)))
                .addParameter(value, type.className().copy(nullable = nullable))
                .returns(returns)
                .addStatement(
                    "return %N.%N(%N, %T, %L)",
                    scope,
                    factory,
                    value,
                    mapper.className(),
                    adapter
                )

        val optional = Shuttle.Reference.optional.className().parameterizedBy(reference)

        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "OptionalLiteral${type.shortClassName}")
            .build()

        val literals = listOf(
            literal(nullable = false, reference, "CompositeLiteral").build(),
            literal(nullable = true, optional, "OptionalCompositeLiteral")
                .addAnnotation(jvmName)
                .build()
        )

        return literals + typedNull(type, mapper, optional, adapter)
    }

    // The typed null of a composite: Null(Duration) with its companion, like Null(Int), or
    // Null(Status::class) for a type without one. Their JVM names differ by type.
    private fun typedNull(
        type: ClassId,
        mapper: ClassId,
        optional: TypeName,
        adapter: CodeBlock
    ): FunSpec {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type)
        val companion = (symbol as? FirRegularClassSymbol)?.resolvedCompanionObjectSymbol?.classId
        val scope = ClientServiceNames.scopeContext.asString()
        val literalScope = Shuttle.Client.LiteralScope.classId.className()

        val parameter = companion?.className()
            ?: KClass::class.asClassName().parameterizedBy(type.className())

        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "Null${type.shortClassName}")
            .build()

        return FunSpec.builder("Null")
            .contextParameters(listOf(ContextParameter(scope, literalScope)))
            .apply {
                if (companion == null) {
                    addAnnotation(jvmName)
                }
            }
            .addParameter("type", parameter)
            .returns(optional)
            .addStatement(
                "return %N.OptionalCompositeLiteral(null, %T, %L)",
                scope,
                mapper.className(),
                adapter
            )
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
    // A defaulted field of a function input is a nullable parameter defaulting to null, like
    // startIndex: IntReference? = null. Left out, it travels absent and the server applies the
    // Kotlin default.
    private fun fields(twin: ClassId): List<ParameterSpec>? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(twin) as? FirClassSymbol<*>
            ?: return null

        val constructor = symbol.primaryConstructorIfAny(session) ?: return null
        val defaulted = defaultedFields(twin)

        return constructor.valueParameterSymbols.map { parameter ->
            val name = parameter.name.asString()
            val type = parameter.resolvedReturnType.typeName(session)
            val optional = (type as? ParameterizedTypeName)?.typeArguments?.singleOrNull()

            if (parameter.name !in defaulted || optional == null) {
                return@map ParameterSpec(name, type)
            }

            ParameterSpec.builder(name, optional.copy(nullable = true)).defaultValue("null").build()
        }
    }

    // The defaulted fields of the model of an Import twin, when it is a function input.
    private fun defaultedFields(twin: ClassId): Set<Name> {
        val model = twin.outerClassId ?: return emptySet()

        if (twin.shortClassName != Shuttle.Adapter.importName) {
            return emptySet()
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>
            ?: return emptySet()

        if (!symbol.hasAnnotation(Shuttle.Annotation.FunctionInput.classId, session)) {
            return emptySet()
        }

        val parameters = symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        return parameters.filter { it.hasDefaultValue }.mapTo(mutableSetOf()) { it.name }
    }

    // A field passed to its twin. A left out defaulted field is Null, a given one Optional.
    private fun argument(field: ParameterSpec): CodeBlock = if (field.defaultValue == null) {
        CodeBlock.of("%N", field)
    } else {
        CodeBlock.of("%N?.let { Optional(it) } ?: Null", field)
    }

    // ConcreteCatchable<Model, Model.Export>, or Catchable when abstract
    private fun catchable(fault: ServiceFault): TypeName {
        val model = ServiceType.model(fault.model, session)

        return fault.catchable().className()
            .parameterizedBy(model.model.className(), model.export.className())
    }
}

// A program called on its input, or on the first field of its input model.
private class ExtensionCall(
    val receiver: TypeName,
    val parameters: List<ParameterSpec>,
    val argument: CodeBlock
)

private val Comparisons = listOf("LessThan", "LessThanOrEqual", "GreaterThan", "GreaterThanOrEqual")
