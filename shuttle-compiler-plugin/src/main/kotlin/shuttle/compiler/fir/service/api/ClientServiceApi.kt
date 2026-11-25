package shuttle.compiler.fir.service.api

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
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.joinToCode
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.ScopeSession
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.lookupSuperTypes
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.FirTypeScope
import org.jetbrains.kotlin.fir.scopes.unsubstitutedScope
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import shuttle.compiler.fir.isSealedModel
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.resolve.checkers.OptInNames
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.KotlinPrimitiveArrays
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.FunctionInputTwin
import shuttle.compiler.fir.heldFields
import shuttle.compiler.fir.sealedObjectRoot
import shuttle.compiler.fir.sealedObjects
import shuttle.compiler.fir.service.ClientServiceNames
import shuttle.compiler.fir.service.FunctionKind
import shuttle.compiler.fir.service.InlineType
import shuttle.compiler.fir.service.InlineValue
import shuttle.compiler.fir.service.ServiceDescription
import shuttle.compiler.fir.service.ServiceFault
import shuttle.compiler.fir.service.ServiceFunction
import shuttle.compiler.fir.service.ServiceInline
import shuttle.compiler.fir.service.ServiceLambda
import shuttle.compiler.fir.service.ServiceNames
import shuttle.compiler.fir.service.ServiceType
import shuttle.compiler.fir.service.SignatureFunction
import shuttle.compiler.fir.service.SignatureModel
import shuttle.compiler.fir.service.SignatureType
import shuttle.compiler.fir.service.ancestorMapper
import shuttle.compiler.fir.service.automaticMapped
import shuttle.compiler.fir.service.automaticMapper
import shuttle.compiler.fir.service.deprecation
import shuttle.compiler.fir.service.holdsHandle
import shuttle.compiler.fir.service.isEnum
import shuttle.compiler.fir.service.mapperTransfer
import shuttle.compiler.fir.service.varargElement
import shuttle.compiler.fir.adapter.FunctionOutputTwin
import shuttle.compiler.fir.adapter.TwinField
import kotlin.reflect.KClass
import org.jetbrains.kotlin.fir.types.isSubtypeOf

internal class ClientServiceApi(
    private val session: FirSession,
    private val clientService: ClassId,
    serviceId: ClassId,
    private val service: ServiceDescription
) {

    private val serviceName = clientService.className()

    private val provider =
        clientService.createNestedClassId(ClientServiceNames.provider).className()

    private val scope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(STAR)

    private val container = Shuttle.Client.Service.ServiceContainer.classId.className()
        .parameterizedBy(producerOf(provider))

    // The members keeping the KDoc of the service, compiled in it when it comes from another
    // module, each named after its function.
    private val documentation = documentation(serviceId)

    // The opt-in markers the service exposes, which generated code uses freely.
    private val exposedOptIns = service.functions.flatMap(::optIns).distinct()

    // The Import fields of the synthesized input models, which programs pass. They are read from
    // the signature, since the models are written with this API and do not exist yet.
    private val synthesizedFields: Map<ClassId, List<ParameterSpec>> = buildMap {
        service.functions.forEach { function ->
            val input = function.models?.input ?: return@forEach

            // A defaulted field may be left out, so it travels nullable and its program
            // parameter is a nullable optional defaulting to null. A nullable one also sits
            // behind a presence.
            val parameters = input.fields.map { (name, type) ->
                val defaulted = name in input.defaults
                val travelling = if (defaulted) {
                    type.lookupTag.classId.constructClassLikeType(type.typeArguments, true)
                } else {
                    type
                }

                val field = FunctionInputTwin.field(travelling, session) as? TwinField.Mapped
                    ?: return@forEach

                val typeName = field.type.typeName(session)

                if (!defaulted) {
                    return@map ParameterSpec(name.asString(), typeName)
                }

                val optional = if (type.isMarkedNullable) {
                    Shuttle.Reference.optional.className().parameterizedBy(typeName)
                } else {
                    typeName
                }

                val value = (optional as ParameterizedTypeName).typeArguments.single()

                ParameterSpec.builder(name.asString(), value.copy(nullable = true))
                    .defaultValue("null")
                    .build()
            }

            put(ServiceType.Model(input.model, transfer = false).import, parameters)
        }
    }

    // The type the program returns, the block scope of the lambdas of inline functions.
    private val returnType = TypeVariableName("Return")

    private val inlineScope = Shuttle.Client.BlockScope.classId.className()
        .parameterizedBy(returnType)

    private val anyScope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(STAR)

    private val ignorable = AnnotationSpec
        .builder(StandardClassIds.Annotations.IgnorableReturnValue.className())
        .build()

    // Enums no composite maps, which cross through EnumMapper.
    private val enums = object {

        operator fun contains(classId: ClassId): Boolean = session.isEnum(classId)
    }

    // The scope of a lambda body, which returns nothing from the program.
    private val lambdaScope = Shuttle.Client.BlockScope.classId.className()
        .parameterizedBy(NOTHING)

    // The service API for regular code, and the DSL for programs in a dsl subpackage.
    // Apart, a fault property never conflicts with the fault class it is named after.
    // The interface of the inline functions the client service writes comes from FIR.
    fun files(): List<FileSpec> = listOf(api(), dsl())

    // The direct calls. A function passing a handle, which never leaves the server, is only
    // called by programs, like one taking lambdas, which only programs write, one called on an
    // object with a member of its name, like Clock.System.now, which the member would shadow,
    // and one marked program-only.
    private fun api(): FileSpec {
        // Generated code may use what the service deprecates or marks for opt-in, the
        // declarations exposing it carry the deprecation and the marker instead.
        val file = FileSpec.builder(
            clientService.packageFqName.asString(),
            "${clientService.shortClassName}Api"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(FILE)
                .addMember("%S", "DEPRECATION").build()
        )

        val functions = service.functions.filter { function ->
            !function.holdsHandle() &&
                    !function.signature.programOnly &&
                    function.signature.lambdas.isEmpty() &&
                    !function.isShadowed()
        }

        // A flow function calls the generated API helper, a generic one the generic adapters.
        val helpers = functions.any { it.flow || it.signature.typeParameters.isNotEmpty() }
        optIn(helpers)?.let(file::addAnnotation)

        functions.forEach { function ->
            val direct = direct(function)?.toBuilder() ?: return@forEach
            val kdoc = kdoc(ServiceNames.documented(function.name, function.key))

            file.addFunction(direct.addAnnotations(annotations(function)).kdoc(kdoc).build())
        }

        signatures()?.let(file::addType)

        return file.build()
    }

    // A synthesized model holds the wire types of its fields.
    private fun ServiceFunction.holdsHandle(): Boolean {
        val input = models?.input?.fields?.any { it.second.holdsHandle(session) }
            ?: input.holdsHandle(session)

        val output = models?.output?.value?.holdsHandle(session) ?: output.holdsHandle(session)

        return input || output
    }

    // internal object ServiceSignatures { @FunctionInput class Name3Input(fields) ... }
    // The models functions of the service body cross the wire through. Null without any.
    private fun signatures(): TypeSpec? {
        // The input of a generic function is a transfer model, the only generic model it takes.
        val models = service.functions.flatMap { function ->
            val input = if (function.signature.typeParameters.isEmpty()) {
                Shuttle.Annotation.FunctionInput.classId
            } else {
                Shuttle.Annotation.FunctionTransfer.classId
            }

            listOfNotNull(
                function.models?.input?.type(input),
                function.models?.output?.type(Shuttle.Annotation.FunctionOutput.classId)
            )
        }

        if (models.isEmpty()) {
            return null
        }

        return TypeSpec.objectBuilder(ClientServiceNames.signatures(clientService).className())
            .addModifiers(KModifier.INTERNAL)
            .addTypes(models)
            .build()
    }

    // A parameter of the synthesized input, or of its direct call. A defaulted one defaults to the
    // function computing it, like Service.Defaults.name3Parameter(receiver, other).
    private fun SignatureModel.parameter(name: Name, type: TypeName): ParameterSpec {
        val default = defaults[name] ?: return ParameterSpec(name.asString(), type)
        val function = default.function
        val arguments = default.parameters.map { CodeBlock.of("%N", it.asString()) }.joinToCode()

        return ParameterSpec.builder(name.asString(), type)
            .defaultValue(
                "%T.%N(%L)",
                function.classId!!.className(),
                function.callableName.asString(),
                arguments
            )
            .build()
    }

    // @Annotation class Model(val field: Type, ...), or Model<T> holding type parameters
    private fun SignatureModel.type(annotation: ClassId): TypeSpec {
        val constructor = FunSpec.constructorBuilder()

        val properties = fields.mapIndexed { index, (name, type) ->
            val declared = written.getOrNull(index)?.second
            val typeName = declared?.valueTypeName() ?: type.typeName(session)
            constructor.addParameter(parameter(name, typeName))

            PropertySpec.builder(name.asString(), typeName)
                .initializer("%N", name.asString())
                .build()
        }

        return TypeSpec.classBuilder(model.shortClassName.asString())
            .addAnnotation(annotation.className())
            .addTypeVariables(typeParameters.map { TypeVariableName(it.asString()) })
            .primaryConstructor(constructor.build())
            .addProperties(properties)
            .build()
    }

    // The program functions, fault properties and throw factories.
    private fun dsl(): FileSpec {
        val file = FileSpec.builder(
            ClientServiceNames.dsl(clientService).asString(),
            "${clientService.shortClassName}Dsl"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(FILE)
                .addMember("%S", "FunctionName")
                .addMember("%S", "DEPRECATION")
                .build()
        )

        optIn(helpers = true)?.let(file::addAnnotation)

        val functionPrograms = service.functions.flatMap { function ->
            val kdoc = kdoc(ServiceNames.documented(function.name, function.key))
            programs(function).map { it.copy(annotations = annotations(function), kdoc = kdoc) }
        }
        val inherited = inheritedPrograms(functionPrograms)
        val receivers = receiverPrograms(functionPrograms)

        val inlines = service.inlines.mapNotNull { inline ->
            val kdoc = kdoc(ServiceNames.documented(inline.name, inline.key))
            inline(inline)?.copy(kdoc = kdoc)
        }

        // The stdlib takes Kotlin values too, like JoinToString(",").
        val valued = when (clientService) {
            Shuttle.Client.Stdlib.clientService -> {
                (functionPrograms + inlines).mapNotNull { it.withValues() }
            }

            else -> emptyList()
        }

        val programs = functionPrograms + inherited + receivers + inlines + valued

        // A context variant compiles like the extension it calls, its context then its receiver.
        val jvmNames = programs.jvmNames() + receivers.associateWith { "${it.name}_receiver" }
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

            val transfer = mapper.mapperTransfer(session) ?: return@forEach
            val mapperCode = CodeBlock.of("%T", mapper.className())

            literals(type, mapperCode, transfer, reference).forEach(file::addFunction)

            // A hierarchy of objects keeps its narrowing, compared through its mapper.
            if (session.sealedObjects(type) != null) {
                sealedObjects(file, type, mapped = true)
            } else {
                file.addFunction(compositeWhen(type, reference))
            }
        }

        // A subtype of a composite crosses through its mapper, checked when unmapped. Its
        // reference is one of the composite, so it fills what takes the composite.
        compositeSubtypes.forEach { type ->
            val mapper = subtypeMapper(type) ?: return@forEach
            val reference = compositeReference(type)
            val mapped = session.automaticMapped(type, mapper)

            val aliased = ServiceType.Composite(type, mapper, mapped).programOutput()
            file.addTypeAlias(TypeAliasSpec.builder(reference.simpleName, aliased).build())

            val transfer = mapper.mapperTransfer(session) ?: return@forEach
            val mapperCode = mapperCode(type, mapper)

            literals(type, mapperCode, transfer, reference).forEach(file::addFunction)
        }

        sealedObjectTypes.forEach { type -> sealedObjects(file, type, mapped = false) }

        return file.build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Direct
    ///////////////////////////////////////////////////////////////////////////

    // suspend fun ServiceContainer<out Provider>.name(input: Input): Output
    // A function of the service body takes its parameters, and its receiver first, like the
    // fields of its synthesized input. The call runs in the calling coroutine.
    private fun direct(function: ServiceFunction): FunSpec? {
        if (function.signature.typeParameters.isNotEmpty()) {
            return genericDirect(function)
        }

        if (function.flow) {
            return directFlow(function)
        }

        val value = function.models?.output?.value?.typeName(session)
            ?: function.output.valueTypeName()

        val input = function.models?.input

        val passed = input?.fields?.map { (name, type) ->
            function.direct(input.parameter(name, type.typeName(session)))
        }

        val parameters = passed?.map { it.first } ?: listOfNotNull(
            function.input.valueTypeNameOrNull()?.let {
                ParameterSpec(function.directParameter.asString(), it)
            }
        )

        val argument = when {
            input != null -> CodeBlock.of(
                "%T(%L)",
                input.model.className(),
                passed.orEmpty().map { it.second }.joinToCode()
            )

            parameters.isEmpty() -> CodeBlock.of("Unit")
            else -> CodeBlock.of("%N", parameters.single())
        }

        // A setter is named like Kotlin's, setName.
        val name = if (function.signature.setter) {
            "set${function.name.asString().replaceFirstChar(Char::uppercaseChar)}"
        } else {
            function.name.asString()
        }

        val direct = FunSpec.builder(name)
            .addModifiers(KModifier.SUSPEND)
            .directReceiver(function)
            .addParameters(parameters)

        return if (value == UNIT) {
            direct.addStatement("%L", directCall(function, argument)).build()
        } else {
            direct.returns(value).addStatement("return %L", directCall(function, argument)).build()
        }
    }

    // A vararg parameter takes its elements, like Kotlin's. The input holds their array, copied
    // from an Array<out T>, the type of the vararg of an Array.
    private fun ServiceFunction.direct(parameter: ParameterSpec): Pair<ParameterSpec, CodeBlock> {
        val vararg = varargElement(parameter) ?: return parameter to CodeBlock.of("%N", parameter)
        val elements = ParameterSpec.builder(parameter.name, vararg, KModifier.VARARG).build()

        val argument = if (parameter.type is ParameterizedTypeName) {
            CodeBlock.of("arrayOf(*%N)", elements)
        } else {
            CodeBlock.of("%N", elements)
        }

        return elements to argument
    }

    // The type of the elements of the vararg parameter: the argument of its Array, or the builtin
    // of its primitive array. Null for any other parameter.
    private fun ServiceFunction.varargElement(parameter: ParameterSpec): TypeName? {
        val vararg = signature.vararg?.takeIf { it.asString() == parameter.name } ?: return null
        val type = signature.parameters.first { it.first == vararg }.second

        return when (val typeName = parameter.type) {
            is ParameterizedTypeName -> typeName.typeArguments.single()
            else -> KotlinPrimitiveArrays[type.classId]?.className()
        }
    }

    // fun ServiceContainer<out Provider>.name(parameters): Flow<Element>
    // Each collection runs one invocation, emitting into the collector its input ends with.
    private fun directFlow(function: ServiceFunction): FunSpec {
        val input = function.models!!.input!!
        val (collector, collectorType) = input.fields.last()

        val passed = input.fields.dropLast(1).map { (name, type) ->
            function.direct(input.parameter(name, type.typeName(session)))
        }

        val parameters = passed.map { it.first }

        val element = (collectorType.typeName(session) as ParameterizedTypeName).typeArguments
            .single()

        val arguments = passed.map { it.second } + CodeBlock.of("%N", collector.asString())

        val argument = CodeBlock.of(
            "%T(%L)",
            input.model.className(),
            arguments.joinToCode()
        )

        val invocationFlow = Shuttle.Client.Stream.invocationFlow

        val flow = MemberName(
            invocationFlow.packageName.asString(),
            invocationFlow.callableName.asString()
        )

        return FunSpec.builder(function.name.asString())
            .directReceiver(function)
            .addParameters(parameters)
            .returns(Kotlinx.Coroutines.Flow.flow.className().parameterizedBy(element))
            .addStatement(
                "return %M { %N -> %L }",
                flow,
                collector.asString(),
                directCall(function, argument)
            )
            .build()
    }

    // services[ClientService].name$key(argument), or container.services for a function called on
    // an object.
    private fun directCall(function: ServiceFunction, argument: CodeBlock): CodeBlock {
        val services = if (function.objectReceiver == null) {
            CodeBlock.of("services")
        } else {
            CodeBlock.of("%N.services", ClientServiceNames.container.asString())
        }

        return CodeBlock.of(
            "%L[%T].%N(%L)",
            services,
            serviceName,
            ClientServiceNames.property(function.name, function.key).asString(),
            argument
        )
    }

    // The container is the receiver. A function called on an object has the object instead, the
    // container as context, like SQLite.open(name) in with(client), so the object only names it.
    private fun FunSpec.Builder.directReceiver(function: ServiceFunction): FunSpec.Builder {
        val namespace = function.objectReceiver ?: return receiver(container)
        val context = ContextParameter(ClientServiceNames.container.asString(), container)

        return contextParameters(listOf(context)).receiver(namespace.className())
    }

    // Whether its object has a member of its name, which a direct call on the object would call.
    @OptIn(SymbolInternals::class)
    private fun ServiceFunction.isShadowed(): Boolean {
        val namespace = objectReceiver ?: return false
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(namespace)
        val owner = (symbol as? FirClassSymbol<*>)?.fir ?: return false
        val scope = owner.unsubstitutedScope(session, ScopeSession(), false, null)
        var shadowed = false

        scope.processFunctionsByName(name) { shadowed = true }
        scope.processPropertiesByName(name) { shadowed = true }

        return shadowed
    }

    // The single parameter of a plain input: as declared, or the receiver it is called on.
    private val ServiceFunction.directParameter: Name
        get() = signature.values.singleOrNull()?.first
            ?: ServiceNames.receiver.takeIf { signature.receiver != null && objectReceiver == null }
            ?: ClientServiceNames.input

    ///////////////////////////////////////////////////////////////////////////
    // Programs
    ///////////////////////////////////////////////////////////////////////////

    // The program functions of a service function. The setter of a var sets the property of its
    // getter, or is SetName for a property without receiver, read by a function.
    private fun programs(function: ServiceFunction): List<ApiProgram> {
        if (function.signature.setter) {
            return accessPrograms(function).filter { !it.property }.map { setter ->
                setter.copy(name = "Set${setter.name}")
            }
        }

        val setter = service.functions.firstOrNull { other ->
            other.signature.setter &&
                    other.name == function.name &&
                    other.signature.receiver?.canonical == function.signature.receiver?.canonical
        }

        val setterBody = setter?.let { accessPrograms(it).singleOrNull()?.body }

        return accessPrograms(function).map { program ->
            val body = setterBody?.takeIf { program.property }
            if (body != null) program.copy(setter = body) else program
        }
    }

    // A model input is flattened into the fields of its Import.
    // An extension takes the first field as receiver, an object input is only the receiver.
    // A function called on an object, a factory on its composite's companion included, takes
    // every input as a parameter.
    private fun accessPrograms(function: ServiceFunction): List<ApiProgram> {
        if (function.signature.typeParameters.isNotEmpty()) {
            return genericPrograms(function)
        }

        if (function.operator) {
            return operatorPrograms(function)
        }

        if (function.flow) {
            return flowPrograms(function)
        }

        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, function.key).asString()
        val self = CodeBlock.of("this@%N", name)

        val returns = programReturn(function) ?: return emptyList()
        val wrapped = function.models?.output != null
        val lambdas = function.signature.lambdas.map { programLambda(it) ?: return emptyList() }

        fun program(
            receiver: ParameterSpec?,
            parameters: List<ParameterSpec>,
            argument: CodeBlock?
        ) = ApiProgram(
            name = name,
            receiver = receiver,
            parameters = parameters + lambdas.map { it.first },
            returns = returns,
            body = programBody(
                property = property,
                argument = argument,
                output = function.output,
                wrapped = wrapped,
                lambdas = lambdas.map { it.second }
            ),
            property = function.kind == FunctionKind.Property && receiver != null,
            modifiers = listOfNotNull(
                KModifier.INFIX.takeIf {
                    function.signature.infix && receiver != null && parameters.size == 1 &&
                        lambdas.isEmpty()
                }
            ),
            annotations = listOfNotNull(suspending(function))
        )

        val objectReceiver = function.objectReceiver

        if (objectReceiver != null) {
            val receiver = ParameterSpec.unnamed(objectReceiver.className())
            return parameterPrograms(function, receiver, ::program)
        }

        // A regular function takes its input as a parameter, like sqrt(value).
        if (function.kind == FunctionKind.Regular && function.input !is Model) {
            return parameterPrograms(function, receiver = null, program = ::program)
        }

        return when (val input = function.input) {
            None -> listOf(program(null, emptyList(), null))

            is Builtin -> listOf(
                program(ParameterSpec.unnamed(input.reference.className()), emptyList(), self)
            )

            is ServiceType.Generic -> listOf(
                program(ParameterSpec.unnamed(input.reference()), emptyList(), self)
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

            is Model -> {
                val fields = fields(input.import) ?: return emptyList()
                val import = input.import.className()

                // An extension or a property is called on the first field, its receiver.
                val called = function.kind == FunctionKind.Extension ||
                        function.kind == FunctionKind.Property

                val receiver = fields.firstOrNull()?.takeIf { called }
                val passed = fields.drop(if (receiver != null) 1 else 0)
                    .map { function.programParameter(it) }

                val arguments = listOfNotNull(receiver?.let { self }) + passed.map { it.second }

                val flattened = program(
                    receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
                    parameters = passed.map { it.first },
                    argument = CodeBlock.of("%T(%L)", import, arguments.joinToCode())
                )

                listOf(flattened)
            }
        }
    }

    // The members a resource inherits from a handle marker it extends, like Buffer from
    // ReadableBuffer, called on its handle: buffer.ReadBytes() is buffer.AsHandle().ReadBytes().
    // A member the resource declares itself wins, like an override.
    private fun inheritedPrograms(programs: List<ApiProgram>): List<ApiProgram> {
        val handle = Shuttle.Reference.handle.className()
        val resource = Shuttle.Reference.resource.className()

        fun ApiProgram.on(wrapper: ClassName): TypeName? {
            val type = receiver?.type as? ParameterizedTypeName ?: return null
            return type.typeArguments.singleOrNull()?.takeIf { type.rawType == wrapper }
        }

        fun ApiProgram.signature() = name to parameters.map { it.type }

        return service.resources.flatMap { marker ->
            val parents = handleParents(marker).map { it.className() }
            val markerType = marker.className()
            val own = programs.filter { it.on(resource) == markerType }.map { it.signature() }

            programs
                .filter { it.on(handle) in parents && it.signature() !in own }
                .map { it.inheritedBy(resource.parameterizedBy(markerType)) }
        }
    }

    // The members of a marker some lambda takes as receiver, callable through the context its body
    // gets: Index() is receiver.Index(), like a call on the receiver of a Kotlin lambda.
    private fun receiverPrograms(programs: List<ApiProgram>): List<ApiProgram> {
        val markers = service.functions
            .flatMap { it.signature.lambdas }
            .filter { it.second.extension }
            .map { it.second.arguments.first().classId }
            .toSet()

        val references = markers.associateBy { marker ->
            val wrapper = if (marker in service.resources) {
                Shuttle.Reference.resource
            } else {
                Shuttle.Reference.handle
            }

            wrapper.className().parameterizedBy(marker.className())
        }

        val receiver = Name.identifier("receiver").asString()

        return programs.filter { it.receiver?.type in references }.map { program ->
            val context = ContextParameter(receiver, program.receiver!!.type)

            val body = if (program.property) {
                CodeBlock.of("return %N.%N\n", receiver, program.name)
            } else {
                val arguments = program.parameters.map { CodeBlock.of("%N", it) }.joinToCode()
                CodeBlock.of("return %N.%N(%L)\n", receiver, program.name, arguments)
            }

            val setter = program.setter?.let {
                CodeBlock.of("%N.%N = value\n", receiver, program.name)
            }

            // Without receiver, an infix function is no longer one.
            program.copy(
                receiver = null,
                body = body,
                modifiers = program.modifiers - KModifier.INFIX,
                contexts = contexts(scoped = true) + context,
                setter = setter
            )
        }
    }

    // The handle markers a resource marker extends.
    private fun handleParents(marker: ClassId): List<ClassId> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(marker)
            as? FirClassSymbol<*> ?: return emptyList()

        val supertypes = lookupSuperTypes(symbol, lookupInterfaces = true, deep = true, session)
        return supertypes.map { it.lookupTag.classId }.filter { it in service.handles }
    }

    private fun ApiProgram.inheritedBy(receiver: TypeName): ApiProgram {
        val callable = Shuttle.Client.Dsl.Reference.asHandle
        val asHandle = MemberName(callable.packageName.asString(), callable.callableName.asString())

        val body = if (property) {
            CodeBlock.of("return %M().%N\n", asHandle, name)
        } else {
            val arguments = parameters.map { CodeBlock.of("%N", it) }.joinToCode()
            CodeBlock.of("return %M().%N(%L)\n", asHandle, name, arguments)
        }

        val setter = setter?.let { CodeBlock.of("%M().%N = value\n", asHandle, name) }

        return copy(receiver = ParameterSpec.unnamed(receiver), body = body, setter = setter)
    }

    // @Deprecated(message, level = DeprecationLevel.LEVEL), copied from the function, its marker,
    // or a type it passes, so users of the generated code get the warning the declaration gives.
    private fun deprecation(function: ServiceFunction): AnnotationSpec? {
        val signature = function.signature

        val deprecation = signature.deprecation ?: signature.passedTypes().firstNotNullOfOrNull {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(it.classId)
            symbol?.resolvedAnnotationsWithArguments?.deprecation(file = null)
        } ?: return null

        return AnnotationSpec.builder(Deprecated::class)
            .addMember("%S", deprecation.message)
            .apply {
                deprecation.level?.let { level ->
                    addMember("level = %T.%L", DeprecationLevel::class, level)
                }
            }
            .build()
    }

    @OptIn(SymbolInternals::class)
    private fun documentation(serviceId: ClassId): FirTypeScope? {
        val documentation = ServiceNames.documentation(serviceId)
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(documentation)

        return (symbol as? FirClassSymbol<*>)?.fir?.unsubstitutedScope(
            useSiteSession = session,
            scopeSession = ScopeSession(),
            withForcedTypeCalculator = false,
            memberRequiredPhase = null
        )
    }

    // The KDoc of a member of the service, which the declarations calling it take.
    private fun kdoc(member: Name): String? {
        var kdoc: String? = null

        documentation?.processFunctionsByName(member) { function ->
            val annotation = function.resolvedAnnotationsWithArguments.firstOrNull {
                it.toAnnotationClassIdSafe(session) == Shuttle.Annotation.KDoc.classId
            }

            val text = annotation?.argumentMapping?.mapping?.get(Shuttle.Annotation.KDoc.text)
            kdoc = (text as? FirLiteralExpression)?.value as? String
        }

        return kdoc
    }

    // The deprecation and the opt-in markers of the declaration a generated one calls.
    private fun annotations(function: ServiceFunction): List<AnnotationSpec> =
        listOfNotNull(deprecation(function)) + optIns(function).map {
            AnnotationSpec.builder(it).build()
        }

    // The opt-in markers of the function, its resource or handle marker, its service, or a type it
    // passes, so users of the generated code opt in like they would for the declaration.
    private fun optIns(function: ServiceFunction): List<ClassName> {
        val signature = function.signature

        val types = signature.passedTypes().flatMap { type ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.classId)
            symbol?.resolvedAnnotationsWithArguments.orEmpty().mapNotNull {
                it.toAnnotationClassIdSafe(session)
            }
        }

        return (signature.annotations + types).distinct()
            .filter { it.isOptInMarker() }
            .map { it.className() }
    }

    private fun ClassId.isOptInMarker(): Boolean = session.symbolProvider
        .getClassLikeSymbolByClassId(this)
        ?.hasAnnotation(OptInNames.REQUIRES_OPT_IN_CLASS_ID, session) == true

    // The types the function passes, their type arguments included.
    private fun SignatureFunction.passedTypes(): Sequence<SignatureType> = generateSequence(
        listOfNotNull(receiver, output) + parameters.map { it.second }
    ) { types -> types.flatMap { it.arguments }.takeIf { it.isNotEmpty() } }.flatten()

    // @file:OptIn(ShuttleGeneratedApi::class, ...), for the helpers generated code calls, and the
    // opt-in markers it uses. Null without any.
    private fun optIn(helpers: Boolean): AnnotationSpec? {
        val generated = Shuttle.Annotation.ShuttleGeneratedApi.classId.className()
        val classes = listOfNotNull(generated.takeIf { helpers }) + exposedOptIns

        if (classes.isEmpty()) {
            return null
        }

        return AnnotationSpec.builder(ClassName("kotlin", "OptIn")).useSiteTarget(FILE)
            .apply { classes.forEach { addMember("%T::class", it) } }
            .build()
    }

    // Every input is a parameter, the object is only the receiver, like Instant.Parse(text).
    // Without an object, the function is top-level, like Sqrt(value).
    private fun parameterPrograms(
        function: ServiceFunction,
        receiver: ParameterSpec?,
        program: (ParameterSpec?, List<ParameterSpec>, CodeBlock?) -> ApiProgram
    ): List<ApiProgram> {
        val value = function.parameterName.asString()

        fun single(type: TypeName) = listOf(
            program(receiver, listOf(ParameterSpec(value, type)), CodeBlock.of("%N", value))
        )

        return when (val input = function.input) {
            None -> listOf(program(receiver, emptyList(), null))
            is Builtin -> single(input.reference.className())
            is ServiceType.Generic -> single(input.reference())
            is Resource -> single(input.reference())
            is Handle -> single(input.reference())
            is Composite -> single(input.reference())

            is Model -> {
                val import = input.import.className()
                val passed = fields(input.import)?.map { function.programParameter(it) }
                    ?: return emptyList()

                val arguments = passed.map { it.second }.joinToCode()
                val parameters = passed.map { it.first }

                listOf(program(receiver, parameters, CodeBlock.of("%T(%L)", import, arguments)))
            }
        }
    }

    // The name of the single parameter a program passes, as declared in the service body.
    private val ServiceFunction.parameterName: Name
        get() = signature.values.singleOrNull()?.first ?: ClientServiceNames.value

    // What a program gets from a function: the reference of its output, or the field of the value
    // a wrapped output holds. Null when that field has no reference.
    private fun programReturn(function: ServiceFunction): TypeName? {
        val output = function.models?.output ?: return function.output.programOutput()
        val field = FunctionOutputTwin.field(output.value, session) as? TwinField.Mapped

        return field?.type?.typeName(session)
    }

    // Operators keep their Kotlin name. Programs compare references, not Kotlin values, so
    // compareTo gives CompareTo and the infix comparisons, and contains an infix Contains.
    private fun operatorPrograms(function: ServiceFunction): List<ApiProgram> {
        val property = ClientServiceNames.property(function.name, function.key).asString()
        val returns = programReturn(function) ?: return emptyList()
        val wrapped = function.models?.output != null

        fun program(name: String, modifier: KModifier?, comparison: String? = null): ApiProgram? {
            val call = extensionCall(function.input, name) ?: return null
            val boolean = Shuttle.Reference.boolean.className()

            val body = programBody(
                property = property,
                argument = call.argument,
                output = function.output,
                comparison = comparison,
                wrapped = wrapped
            )

            return ApiProgram(
                name = name,
                receiver = ParameterSpec.unnamed(call.receiver),
                parameters = call.parameters,
                returns = if (comparison == null) returns else boolean,
                body = body,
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
            is ServiceType.Generic -> ExtensionCall(input.reference(), emptyList(), self)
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
    private fun flowPrograms(function: ServiceFunction): List<ApiProgram> {
        val input = function.input as? Model ?: return emptyList()
        val fields = fields(input.import) ?: return emptyList()
        val collector = fields.lastOrNull() ?: return emptyList()

        val element = (collector.type as? ParameterizedTypeName)?.typeArguments?.singleOrNull()
            ?: return emptyList()

        // The flow is produced in the program, so its elements may be handles, like MatchResult.
        val adapter = function.signature.output.arguments.singleOrNull()
            ?.let { exportAdapter(it, handles = true) }
            ?: return emptyList()

        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, function.key).asString()

        // An object is only the receiver, its input holds no field for it, like SQLite.Logs().
        val objectReceiver = function.objectReceiver?.let { ParameterSpec.unnamed(it.className()) }

        val receiver = fields.first()
            .takeIf { function.kind == FunctionKind.Extension && objectReceiver == null }

        val passed = fields.dropLast(1).drop(if (receiver != null) 1 else 0)
            .map { function.programParameter(it) }

        val parameters = passed.map { it.first }

        val arguments = listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }) +
                passed.map { it.second } + argument(collector)

        val call = CodeBlock.of(
            "%L.%N(%T(%L))",
            implementation(ClientServiceNames.providerContext.asString()),
            property,
            input.import.className(),
            arguments.joinToCode()
        )

        val body = CodeBlock.of(
            "return with(%N) { Produce(%L) { %N -> %L } }\n",
            ClientServiceNames.scopeContext.asString(),
            adapter,
            collector,
            call
        )

        val program = ApiProgram(
            name = name,
            receiver = objectReceiver ?: receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = parameters,
            returns = Shuttle.Reference.flow.className().parameterizedBy(element),
            body = body
        )

        return listOf(program)
    }

    // The adapter programs read the elements of a flow with, like a function output: the
    // reference adapter of a builtin, the companion of a model, or one built for the type.
    // Null for a composite whose mapper is unreadable, or for a handle, which never leaves the
    // server, unless it is the value of a lambda the server calls.
    private fun exportAdapter(type: SignatureType, handles: Boolean = false): CodeBlock? {
        val classId = type.classId

        builtinAdapter(classId, type.nullable)?.let { return it }

        val adapter = when (classId) {
            in service.handles -> if (handles) handleAdapter(classId) else return null

            in service.resources -> CodeBlock.of(
                "%T.of<%T>()",
                Shuttle.Reference.ResourceAdapter.classId.className(),
                classId.className()
            )

            in service.composites, in compositeSubtypes -> {
                val mapper = service.composites[classId] ?: subtypeMapper(classId) ?: return null

                compositeAdapter(classId, mapper) ?: return null
            }

            // A sealed hierarchy of objects no composite maps crosses as the position of its
            // object, an enum no composite maps as the position of its entry.
            in sealedObjectTypes -> {
                val mapper = Shuttle.Adapter.SealedObjectMapper.classId
                compositeAdapter(classId, mapper) ?: return null
            }

            in enums -> compositeAdapter(classId, Shuttle.Adapter.EnumMapper.classId) ?: return null

            StandardClassIds.List -> {
                collectionAdapter(Shuttle.Reference.ListExportAdapter.classId, type) ?: return null
            }

            StandardClassIds.Set -> {
                collectionAdapter(Shuttle.Reference.SetExportAdapter.classId, type) ?: return null
            }

            // An array is built from the list of its elements.
            StandardClassIds.Array -> {
                arrayAdapter(type.arguments.single(), "toTypedArray") ?: return null
            }

            in KotlinPrimitiveArrays -> {
                val builtin = KotlinPrimitiveArrays.getValue(classId)
                val element = SignatureType(builtin, nullable = false, arguments = emptyList())

                arrayAdapter(element, "to${classId.shortClassName}") ?: return null
            }

            StandardClassIds.Map -> {
                val (key, value) = type.arguments.map { exportAdapter(it) ?: return null }

                CodeBlock.of(
                    "%T(%L, %L)",
                    Shuttle.Reference.MapExportAdapter.classId.className(),
                    key,
                    value
                )
            }

            else -> CodeBlock.of("%T", classId.className())
        }

        // A nullable sealed value is one leaf, null when absent, any other sits behind a presence.
        val optional = if (classId.isSealedModel()) {
            Shuttle.Adapter.nullableSealedAdapter.className()
        } else {
            Shuttle.Reference.OptionalExportAdapter.classId.className()
        }

        return if (type.nullable) CodeBlock.of("%T(%L)", optional, adapter) else adapter
    }

    // The reference adapter of a builtin, like Int.adapter, which reads and writes it. Null for
    // any other type.
    private fun builtinAdapter(classId: ClassId, nullable: Boolean): CodeBlock? {
        if (classId !in KotlinBuiltins) {
            return null
        }

        val adapters = Shuttle.Client.Adapter.fqn.asString()

        // A ByteArray has no companion to extend.
        val byteArray = StandardClassIds.primitiveArrayTypeByElementType[StandardClassIds.Byte]

        val adapter = if (classId == byteArray) {
            CodeBlock.of("%M", MemberName(adapters, "ByteArrayAdapter"))
        } else {
            CodeBlock.of("%T.%M", classId.className(), MemberName(adapters, "adapter"))
        }

        return if (nullable) CodeBlock.of("%L.nullable", adapter) else adapter
    }

    private fun ClassId.isSealedModel(): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
        return (symbol as? FirClassSymbol<*>)?.isSealedModel(session) == true
    }

    // ListExportAdapter(element), from the adapter of its elements.
    private fun collectionAdapter(adapter: ClassId, type: SignatureType): CodeBlock? {
        val element = exportAdapter(type.arguments.single()) ?: return null
        return CodeBlock.of("%T(%L)", adapter.className(), element)
    }

    // ArrayExportAdapter(element) { it.toTypedArray() }, or toIntArray() for an IntArray.
    private fun arrayAdapter(element: SignatureType, toArray: String): CodeBlock? {
        val adapter = exportAdapter(element) ?: return null

        return CodeBlock.of(
            "%T(%L) { it.%N() }",
            Shuttle.Reference.ArrayExportAdapter.classId.className(),
            adapter,
            toArray
        )
    }

    // with(scope) { service.name$index(argument) }
    // A comparison compares the result of compareTo with 0, like LessThan(Literal(0)).
    // A wrapped output gives the value it wraps. Lambdas follow the argument, Unit without one.
    // A generic function takes the invocable its adapters make.
    private fun programBody(
        property: String,
        argument: CodeBlock?,
        output: ServiceType,
        comparison: String? = null,
        wrapped: Boolean = false,
        lambdas: List<CodeBlock> = emptyList(),
        adapters: CodeBlock? = null
    ): CodeBlock {
        val arguments = if (lambdas.isEmpty()) {
            argument ?: CodeBlock.of("")
        } else {
            CodeBlock.of("%L, listOf(%L)", argument ?: "Unit", lambdas.joinToCode())
        }

        val invocable = if (adapters == null) {
            CodeBlock.of("%N", property)
        } else {
            val name = Shuttle.Client.GenericFunction.invocable.asString()
            CodeBlock.of("%N.%N(%L)", property, name, adapters)
        }

        val call = CodeBlock.of(
            "%L.%L(%L)%L",
            implementation(ClientServiceNames.providerContext.asString()),
            invocable,
            arguments,
            if (wrapped) ".${ClientServiceNames.value}" else ""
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
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    // name: @BlockDsl BlockScope<Nothing>.(values) -> Result, passed on through lambdaBody.
    // The values read like a function output, the result passes like a function input.
    // A value or result of a type parameter of a generic function is the reference its adapter
    // gives, read or given through GenericAdapter.
    private fun programLambda(
        lambda: Pair<Name, SignatureType>,
        typeArgument: (SignatureType) -> Pair<TypeName, CodeBlock>? = { null }
    ): Pair<ParameterSpec, CodeBlock>? {
        val (name, type) = lambda
        val values = type.arguments.dropLast(1)
        val result = type.arguments.last()

        val valueTypes = values.map { value ->
            typeArgument(value)?.first?.let { return@map it }

            val field = FunctionOutputTwin.field(value.wire(), session) as? TwinField.Mapped
            field?.type?.typeName(session) ?: return null
        }

        val adapters = values.map { value ->
            typeArgument(value)?.second ?: exportAdapter(value, handles = true) ?: return null
        }

        val (resultType, descriptor) = typeArgument(result) ?: lambdaResult(result) ?: return null

        val dsl = AnnotationSpec.builder(Shuttle.Client.BlockDsl.classId.className()).build()

        // A receiver is a context of the body, whose receiver stays the block scope, so the
        // members of its marker are called on it like in Kotlin. Annotated, a function type with
        // a context would hide its block scope: the class of the scope carries the marker.
        val receiver = valueTypes.firstOrNull()?.takeIf { type.extension }
        val unnamed = valueTypes.drop(if (receiver != null) 1 else 0).map(ParameterSpec::unnamed)
        val annotations = if (receiver == null) listOf(dsl) else emptyList()

        val lambdaType = LambdaTypeName.get(
            receiver = lambdaScope,
            parameters = unnamed,
            returnType = resultType,
            contextParameters = listOfNotNull(receiver)
        ).copy(nullable = type.nullable, annotations = annotations)

        val factory = MemberName(
            Shuttle.Client.Dsl.serviceLambda.packageName.asString(),
            Shuttle.Client.Dsl.serviceLambda.callableName.asString()
        )

        // A nullable lambda passes null when the program leaves it out, its only default.
        val body = if (type.nullable) "lambda" else name.asString()
        val read = lambdaBody(
            suspend = type.isSuspendLambda,
            adapters = adapters,
            descriptor = descriptor,
            body = body,
            factory = factory,
            extension = type.extension
        )

        val argument = if (type.nullable) {
            CodeBlock.of("%N?.let { lambda -> %L }", name.asString(), read)
        } else {
            read
        }

        val parameter = ParameterSpec.builder(name.asString(), lambdaType)
            .addAnnotation(taskBody(suspending = type.isSuspendLambda))
            .apply { if (type.nullable) defaultValue("null") }
            .build()

        return parameter to argument
    }

    // The server calls a lambda as another task of the program, which suspends only when the
    // lambda is suspend.
    private fun taskBody(suspending: Boolean): AnnotationSpec {
        val annotation = AnnotationSpec.builder(Shuttle.Annotation.TaskBody.classId.className())
        return annotation.apply { if (!suspending) addMember("suspending = false") }.build()
    }

    // A suspend function suspends its program, which a task that never suspends cannot call.
    private fun suspending(function: ServiceFunction): AnnotationSpec? =
        AnnotationSpec.builder(Shuttle.Annotation.Suspending.classId.className())
            .build()
            .takeIf { function.suspend }

    // ServiceLambda(suspend, body) { values in order, then returning(descriptor) { body(values) } }
    // of any arity. The body itself names a lambda the program defined once.
    // The receiver of a body with one comes first, as its context, then the block scope.
    private fun lambdaBody(
        suspend: Boolean,
        adapters: List<CodeBlock>,
        descriptor: CodeBlock,
        body: String,
        factory: MemberName,
        extension: Boolean
    ): CodeBlock {
        val names = adapters.indices.map { "value$it" }
        val code = CodeBlock.builder().add("%M(%L, %N) {\n", factory, suspend, body).indent()

        names.zip(adapters).forEach { (name, adapter) ->
            code.addStatement("val %N = value(%L)", name, adapter)
        }

        val arguments = names.map { CodeBlock.of("%N", it) }.toMutableList()

        if (extension) {
            arguments.add(1, CodeBlock.of("this"))
        }

        code.addStatement("returning(%L) { %N(%L) }", descriptor, body, arguments.joinToCode())

        return code.unindent().add("}").build()
    }

    // The reference a lambda gives and the descriptor of what crosses: Unit without one, a
    // builtin, handle or composite by its adapter, a model by its companion.
    private fun lambdaResult(result: SignatureType): Pair<TypeName, CodeBlock>? {
        if (result.classId == StandardClassIds.Unit) {
            return UNIT to CodeBlock.of("null")
        }

        if (result.nullable || result.arguments.isNotEmpty()) {
            return null
        }

        val field = FunctionInputTwin.field(result.wire(), session) as? TwinField.Mapped
        val type = field?.type?.typeName(session) ?: return null

        val descriptor = when (result.classId) {
            in service.handles -> handleAdapter(result.classId)

            in KotlinBuiltins, in service.composites, in enums -> {
                exportAdapter(result) ?: return null
            }

            in service.resources -> return null
            else -> CodeBlock.of("%T", result.classId.className())
        }

        return type to descriptor
    }

    private fun SignatureType.wire(): ConeClassLikeType = wire(service.resources, service.handles)

    // HandleAdapter.of<Marker>()
    private fun handleAdapter(marker: ClassId): CodeBlock = CodeBlock.of(
        "%T.of<%T>()",
        Shuttle.Reference.HandleAdapter.classId.className(),
        marker.className()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Inline functions
    ///////////////////////////////////////////////////////////////////////////

    // A nullable builtin parameter takes any optional, so Null fits it, and passes its reference
    // on, like optionalField(value, BuiltinAdapters.NullableInt). A defaulted one is null when the
    // program leaves it out. A vararg one takes the elements, like varargOf(values, Int.adapter).
    // Any other passes as it is.
    private fun parameter(value: InlineValue): Pair<ParameterSpec, CodeBlock> {
        val name = value.name.asString()
        val type = value.type.typeName()

        value.vararg?.let { element ->
            val builtin = (element as? InlineType.Value)?.type as? Builtin
            val adapter = builtin?.let { builtinAdapter(it.value, element.nullable) }

            return varargParameter(name, element.typeName(), adapter)
        }

        if (value.defaulted) {
            val defaulted = ParameterSpec.builder(name, type.copy(nullable = true))
                .defaultValue("null")
                .build()

            return defaulted to CodeBlock.of("%N", defaulted)
        }

        val builtin = (value.type as? InlineType.Value)?.type as? Builtin
        val parameter = ParameterSpec(name, type)

        if (!value.type.nullable || builtin == null) {
            return parameter to CodeBlock.of("%N", parameter)
        }

        val adapters = Shuttle.Reference.BuiltinAdapters.classId.className()
        val adapter = CodeBlock.of("%T.Nullable%L", adapters, builtin.value.shortClassName)
        val optionalField = Shuttle.Client.Adapter.optionalField

        val argument = CodeBlock.of(
            "%M(%N, %L)",
            MemberName(optionalField.packageName.asString(), optionalField.callableName.asString()),
            parameter,
            adapter
        )

        return parameter to argument
    }

    // context(provider: Provider, scope: BlockScope<Return>)
    // fun <Return, T> Receiver.Name(parameters, lambdas): Output =
    //     with(provider[Service].service) { scope.name() }
    // Without a lambda that may return from the program, Return is left out, the scope being a
    // BlockScope<*>, so the type arguments are those of the Kotlin function.
    private fun inline(inline: ServiceInline): ApiProgram? {
        if (!inline.supported) {
            return null
        }

        val name = ClientServiceNames.program(inline.name).asString()
        val values = inline.values!!.map(::parameter)
        val lambdas = inline.lambdas.map(::lambda)
        val returns = inline.lambdas.any { !it.crossinline }
        val receiver = values.firstOrNull()?.first?.takeIf { inline.extension }

        if (inline.extension && receiver == null) {
            return null
        }

        val given = values.drop(if (receiver != null) 1 else 0)
        val rest = given.map { it.first } + lambdas

        val arguments = listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }) +
                given.map { it.second } + lambdas.map { CodeBlock.of("%N", it) }

        val call = CodeBlock.of(
            "%N.%N(%L)",
            ClientServiceNames.scopeContext.asString(),
            inline.member.asString(),
            arguments.joinToCode()
        )

        val body = CodeBlock.of(
            "%Lwith(%N[%T].%N) { %L }\n",
            if (inline.output == InlineType.Unit) "" else "return ",
            ClientServiceNames.providerContext.asString(),
            serviceName,
            ClientServiceNames.service.asString(),
            call
        )

        return ApiProgram(
            name = name,
            receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = rest,
            returns = inline.output!!.typeName(),
            body = body,
            typeVariables = listOfNotNull(returnType.takeIf { returns }) +
                    inline.typeParameters!!.map { it.typeVariable() },
            modifiers = listOfNotNull(KModifier.INFIX.takeIf { inline.infix }),
            annotations = listOfNotNull(ignorable.takeIf { inline.ignorable }),
            contexts = listOf(
                ContextParameter(ClientServiceNames.providerContext.asString(), provider),
                ContextParameter(
                    ClientServiceNames.scopeContext.asString(),
                    if (returns) inlineScope else anyScope
                )
            )
        )
    }

    // name: @BlockDsl BlockScope<Return>.(parameters) -> Output, or BlockScope<*> for a
    // crossinline lambda, which cannot return from the program. A nullable one defaults to null.
    // A vararg one takes several lambdas.
    private fun lambda(lambda: ServiceLambda): ParameterSpec {
        val parameters = lambda.values!!.map { ParameterSpec.unnamed(it.typeName()) }
        val scope = if (lambda.crossinline) anyScope else inlineScope
        val dsl = AnnotationSpec.builder(Shuttle.Client.BlockDsl.classId.className()).build()

        val type = LambdaTypeName.get(scope, parameters, lambda.output!!.typeName())
            .copy(nullable = lambda.nullable, annotations = listOf(dsl))

        val parameter = ParameterSpec.builder(lambda.name.asString(), type)

        if (lambda.vararg) {
            parameter.addModifiers(KModifier.VARARG)
        }

        if (lambda.nullable) {
            parameter.defaultValue("null")
        }

        return parameter.build()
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
                ClientServiceNames.property(fault.name, index.toString()).asString()
            )
            .build()

        return PropertySpec.builder(fault.model.shortClassName.asString(), catchable(fault))
            .contextParameters(contexts(scoped = false))
            .getter(getter)
            .build()
    }

    // context(provider: Provider, scope: BlockScope<*>)
    // fun Fault(fields, cause = null): FaultReference<Model.Export>
    // or, without fields, fun Throw(fault: Catchable<Model, Model.Export>, cause = null): Nothing
    private fun throwable(fault: ServiceFault, index: Int): FunSpec? {
        if (fault.abstract) {
            return null
        }

        val export = ServiceType.model(fault.model, session).export
        val fields = fields(export) ?: return null

        val throwable = Shuttle.Client.Dsl.Reference.throwable.className()
        val faultReference = Shuttle.Client.Dsl.Reference.fault.className()

        val cause = ParameterSpec.builder(
            ClientServiceNames.cause.asString(),
            throwable.copy(nullable = true)
        ).defaultValue("null")
            .build()

        // The Export is named in full, the fault property would shadow its class.
        val exportName = export.asSingleFqName().asString()

        val call = CodeBlock.of(
            "%L.%N(%L(%L), %N)",
            implementation(ClientServiceNames.providerContext.asString()),
            ClientServiceNames.property(fault.name, index.toString()).asString(),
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
            .returns(faultReference.parameterizedBy(export.className()))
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

    // CompositeAdapter<Type, Mapper, Transfer, Reference>(mapper, transfer adapter). The type
    // arguments are written, since the mapper of a subtype is the one of its composite.
    private fun compositeAdapter(type: ClassId, mapper: ClassId): CodeBlock? {
        val transfer = mapper.mapperTransfer(session) ?: return null
        val mapped = session.automaticMapped(type, mapper)
        val reference = ServiceType.Composite(type, mapper, mapped).programOutput()
        val mapperType = (reference as? ParameterizedTypeName)?.typeArguments?.get(1) ?: return null
        val builtin = KotlinBuiltins.indexOf(transfer)

        val transferReference = if (builtin >= 0) {
            Shuttle.Reference.builtins[builtin].className()
        } else {
            transfer.createNestedClassId(Shuttle.Adapter.transferName).className()
        }

        return CodeBlock.of(
            "%T<%T, %T, %T, %T>(%L, %L)",
            Shuttle.Reference.CompositeAdapter.classId.className(),
            type.className(),
            mapperType,
            transfer.className(),
            transferReference,
            mapperCode(type, mapper),
            transferAdapter(transfer)
        )
    }

    // The mapper object, EnumMapper(Type.entries), RootObjects, or SubtypeMapper(mapper,
    // Type::class) for a subtype of what the mapper maps.
    private fun mapperCode(type: ClassId, mapper: ClassId): CodeBlock {
        val (code, own) = when (mapper) {
            Shuttle.Adapter.EnumMapper.classId -> {
                return CodeBlock.of("%T(%T.entries)", mapper.className(), type.className())
            }

            Shuttle.Adapter.SealedObjectMapper.classId -> {
                val root = session.sealedObjectRoot(type)
                CodeBlock.of("%M", sealedObjectsName(root)) to (root == type)
            }

            else -> CodeBlock.of("%T", mapper.className()) to (service.composites[type] == mapper)
        }

        if (own) {
            return code
        }

        return CodeBlock.of(
            "%T(%L, %T::class)",
            Shuttle.Adapter.SubtypeMapper.classId.className(),
            code,
            type.className()
        )
    }

    // The mapper a subtype crosses through: the one of its closest declared composite, or the
    // one of the root of its sealed hierarchy of objects. Null for any other type.
    private fun subtypeMapper(classId: ClassId): ClassId? {
        if (classId in service.composites) {
            return null
        }

        session.ancestorMapper(classId, service.composites)?.let { return it }

        val sealed = Shuttle.Adapter.SealedObjectMapper.classId
        val automatic = session.automaticMapper(classId) == sealed

        return sealed.takeIf { automatic && session.sealedObjectRoot(classId) != classId }
    }

    // BuiltinAdapters.Int for a builtin transfer, the companion of a transfer model otherwise.
    private fun transferAdapter(transfer: ClassId): CodeBlock {
        val adapters = Shuttle.Reference.BuiltinAdapters.classId.className()

        return if (transfer in KotlinBuiltins) {
            CodeBlock.of("%T.%N", adapters, transfer.shortClassName.asString())
        } else {
            CodeBlock.of("%T", transfer.className())
        }
    }

    // context(scope: LiteralScope) fun Literal(value: Type): TypeReference
    // context(scope: LiteralScope) fun Literal(value: Type?): OptionalReference<TypeReference>
    // The JVM name tells the nullable one apart. Empty when the mapper transfer cannot be read.
    private fun literals(
        type: ClassId,
        mapper: CodeBlock,
        transfer: ClassId,
        reference: ClassName
    ): List<FunSpec> {
        val adapter = transferAdapter(transfer)
        val value = ClientServiceNames.value.asString()
        val scope = ClientServiceNames.scopeContext.asString()
        val literalScope = Shuttle.Client.LiteralScope.classId.className()

        fun literal(nullable: Boolean, returns: TypeName, factory: String) =
            FunSpec.builder("Literal")
                .contextParameters(listOf(ContextParameter(scope, literalScope)))
                .addParameter(value, type.className().copy(nullable = nullable))
                .returns(returns)
                .addStatement(
                    "return %N.%N(%N, %L, %L)",
                    scope,
                    factory,
                    value,
                    mapper,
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
        mapper: CodeBlock,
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
                "return %N.OptionalCompositeLiteral(null, %L, %L)",
                scope,
                mapper,
                adapter
            )
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed hierarchies of objects
    ///////////////////////////////////////////////////////////////////////////

    // The sealed hierarchies of objects no composite maps that the service passes, its models
    // and faults included. Each gets its objects, literals and branches, since only the plugin
    // can list them.
    private val sealedObjectTypes: Set<ClassId> by lazy {
        val found = linkedSetOf<ClassId>()

        walkClasses { classId ->
            val automatic = classId !in service.composites &&
                    session.ancestorMapper(classId, service.composites) == null

            // A subtype crosses as the objects of its root, which gets them.
            val objects = automatic &&
                    session.automaticMapper(classId) == Shuttle.Adapter.SealedObjectMapper.classId

            if (objects) {
                found += session.sealedObjectRoot(classId)
            }

            !objects
        }

        found
    }

    // The subtypes of composites that the service passes, its models and faults included, which
    // cross through the mapper of their composite.
    private val compositeSubtypes: Set<ClassId> by lazy {
        val found = linkedSetOf<ClassId>()

        walkClasses { classId ->
            when {
                classId in service.composites -> false

                subtypeMapper(classId) != null -> {
                    found += classId
                    false
                }

                else -> true
            }
        }

        found
    }

    // Visits each class the service passes once, its models and faults included. The classes the
    // fields of a class hold are visited too when the visit of that class returns true.
    private fun walkClasses(descends: (ClassId) -> Boolean) {
        val visited = mutableSetOf<ClassId>()

        fun visitClass(classId: ClassId) {
            if (!visited.add(classId) || !descends(classId)) {
                return
            }

            classId.heldFields(session).forEach { field ->
                visitType(field.resolvedReturnType.fullyExpandedType(session), ::visitClass)
            }
        }

        fun visitSignature(type: SignatureType) {
            visitClass(type.classId)
            type.arguments.forEach(::visitSignature)
        }

        service.functions.forEach { function ->
            val signature = function.signature
            val types = listOfNotNull(signature.receiver, signature.output) +
                    signature.parameters.map { it.second }

            types.forEach(::visitSignature)
        }

        service.faults.forEach { visitClass(it.model) }
    }

    private fun visitType(type: ConeKotlinType, visitClass: (ClassId) -> Unit) {
        val classLike = type as? ConeClassLikeType ?: return

        visitClass(classLike.lookupTag.classId)
        classLike.typeArguments.mapNotNull { it.type }.forEach { visitType(it, visitClass) }
    }

    // internal val TypeObjects = SealedObjectMapper(listOf(objects), listOf(sizes))
    // typealias TypeReference, its literals, infix Is and When. A hierarchy a composite maps has
    // its alias and literals already, its Is and When compare through its mapper.
    private fun sealedObjects(file: FileSpec.Builder, type: ClassId, mapped: Boolean) {
        val objects = session.sealedObjects(type) ?: return
        val mapperId = Shuttle.Adapter.SealedObjectMapper.classId
        val mapperType = mapperId.className().parameterizedBy(type.className())
        val reference = compositeReference(type)
        val name = sealedObjectsName(type)

        val list = objects.map { CodeBlock.of("%T", it.classId.className()) }.joinToCode()
        val sizes = objects.map { CodeBlock.of("%L", it.size) }.joinToCode()

        file.addProperty(
            PropertySpec.builder(name.simpleName, mapperType, KModifier.INTERNAL)
                .initializer("%T(listOf(%L), listOf(%L))", mapperId.className(), list, sizes)
                .build()
        )

        if (!mapped) {
            val composite = ServiceType.Composite(type, mapperId)
            val alias = TypeAliasSpec.builder(reference.simpleName, composite.reference()).build()

            file.addTypeAlias(alias)

            val mapper = CodeBlock.of("%N", name.simpleName)
            literals(type, mapper, StandardClassIds.Int, reference).forEach(file::addFunction)
        }

        file.addFunction(sealedObjectIs(type, reference, name, mapped))
        file.addFunction(sealedObjectWhen(type, reference, name, mapped))
    }

    // context(scope: LiteralScope) infix fun TypeReference.Is(value: Type): BooleanReference,
    // like Kotlin's is: the object, or the whole class of a companion.
    private fun sealedObjectIs(
        type: ClassId,
        reference: ClassName,
        objects: MemberName,
        mapped: Boolean
    ): FunSpec {
        val value = ClientServiceNames.value.asString()
        val dsl = Shuttle.Client.Dsl.fqn.asString()
        val function = FunSpec.builder("Is")

        if (mapped) {
            val scope = ClientServiceNames.scopeContext.asString()
            val literalScope = Shuttle.Client.LiteralScope.classId.className()

            function.contextParameters(listOf(ContextParameter(scope, literalScope)))
                .addStatement(
                    "return %M(this, %N, %N) { Literal(it) }",
                    MemberName(dsl, "mappedObjectIs"),
                    objects.simpleName,
                    value
                )
        } else {
            function.addStatement(
                "return %M(this, %N, %N)",
                MemberName(dsl, "sealedObjectIs"),
                objects.simpleName,
                value
            )
        }

        return function
            .addModifiers(KModifier.INFIX)
            .receiver(reference)
            .addParameter(value, type.className())
            .returns(Shuttle.Reference.boolean.className())
            .build()
    }

    // fun <R, T> BlockScope<R>.When(value: TypeReference, body): Conditional<R, T>, like
    // Kotlin's when on the object, in one jump.
    private fun sealedObjectWhen(
        type: ClassId,
        reference: ClassName,
        objects: MemberName,
        mapped: Boolean
    ): FunSpec {
        val returnType = TypeVariableName("R")
        val result = TypeVariableName("T")
        val scope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(returnType)

        val whenScope = ClassName(
            Shuttle.Client.Dsl.fqn.child(Name.identifier("flow")).asString(),
            "SealedObjectWhenScope"
        ).parameterizedBy(returnType, type.className(), reference, result)

        val conditional = ClassName(
            Shuttle.Client.Dsl.fqn.child(Name.identifier("flow")).asString(),
            "Conditional"
        ).parameterizedBy(returnType, result)

        val body = LambdaTypeName.get(receiver = whenScope, returnType = UNIT)
        val value = ClientServiceNames.value.asString()

        // Every When erases to the same JVM signature, whatever its hierarchy.
        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "When${objects.simpleName.removeSuffix("Objects")}")
            .build()

        return FunSpec.builder("When")
            .addAnnotation(jvmName)
            .addTypeVariables(listOf(returnType, result))
            .receiver(scope)
            .addParameter(value, reference)
            .addParameter("body", body)
            .returns(conditional)
            .apply {
                if (mapped) {
                    addStatement(
                        "return When(%N, %N, { Literal(it) }, body)",
                        value,
                        objects.simpleName
                    )
                } else {
                    addStatement("return When(%N, %N, body)", value, objects.simpleName)
                }
            }
            .build()
    }

    // fun <R, T> BlockScope<R>.When(value: TypeReference, body): Conditional<R, T>, like Kotlin's
    // when on the composite, its branches taking Kotlin values through the Literal of the type.
    // Those of a type comparable with itself also take ranges.
    private fun compositeWhen(type: ClassId, reference: ClassName): FunSpec {
        val returnType = TypeVariableName("R")
        val result = TypeVariableName("T")
        val scope = Shuttle.Client.BlockScope.classId.className().parameterizedBy(returnType)
        val flow = Shuttle.Client.Dsl.fqn.child(Name.identifier("flow")).asString()
        val scopeName = if (type.comparable()) "RangeWhenScope" else "SubjectWhenScope"

        val whenScope = ClassName(flow, scopeName)
            .parameterizedBy(returnType, reference, type.className(), result)

        val conditional = ClassName(flow, "Conditional").parameterizedBy(returnType, result)
        val body = LambdaTypeName.get(receiver = whenScope, returnType = UNIT)
        val value = ClientServiceNames.value.asString()
        val name = type.relativeClassName.pathSegments().joinToString("") { it.asString() }

        // Every When of a composite erases to the same JVM signature.
        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "When$name")
            .build()

        return FunSpec.builder("When")
            .addAnnotation(jvmName)
            .addTypeVariables(listOf(returnType, result))
            .receiver(scope)
            .addParameter(value, reference)
            .addParameter("body", body)
            .returns(conditional)
            .addStatement(
                "return When(%N, { constant: %T -> Literal(constant) }, body)",
                value,
                type.className()
            )
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic functions
    ///////////////////////////////////////////////////////////////////////////

    // suspend fun <T, TReference : Any> ServiceContainer<out Provider>.name(
    //     t: TransferAdapter<T, TReference>, value: T
    // ): Output, its invocable made of the adapters of its type arguments at each call.
    private fun genericDirect(function: ServiceFunction): FunSpec? {
        if (function.kind != FunctionKind.Regular || function.flow) {
            return null
        }

        val adapters = function.invocableAdapters(direct = true) ?: return null
        val model = function.models?.input

        val parameters = function.signature.values.map { (name, type) ->
            ParameterSpec(name.asString(), type.valueTypeName())
        }

        val argument = when {
            model != null -> CodeBlock.of(
                "%T(%L)",
                model.model.className(),
                parameters.map { CodeBlock.of("%N", it) }.joinToCode()
            )

            parameters.isEmpty() -> CodeBlock.of("Unit")
            else -> CodeBlock.of("%N", parameters.single())
        }

        val call = CodeBlock.of(
            "services[%T].%N.%N(%L)(%L)",
            serviceName,
            ClientServiceNames.property(function.name, function.key).asString(),
            Shuttle.Client.GenericFunction.invocable.asString(),
            adapters,
            argument
        )

        val direct = FunSpec.builder(function.name.asString())
            .addModifiers(KModifier.SUSPEND)
            .addTypeVariables(function.typeVariables())
            .receiver(container)
            .addParameters(function.adapterParameters() + parameters)

        val returns = function.signature.output

        return if (returns.classId == StandardClassIds.Unit) {
            direct.addStatement("%L", call).build()
        } else {
            direct.returns(returns.valueTypeName()).addStatement("return %L", call).build()
        }
    }

    // fun <T, TReference : Any> Name(t: TransferAdapter<T, TReference>, value: TReference, ...),
    // like a regular program function taking the adapters of its type arguments first.
    private fun genericPrograms(function: ServiceFunction): List<ApiProgram> {
        if (function.kind != FunctionKind.Regular || function.flow || function.operator) {
            return emptyList()
        }

        val adapters = function.invocableAdapters(direct = false) ?: return emptyList()
        val model = function.models?.input

        val values = function.signature.values.map { (name, type) ->
            ParameterSpec(name.asString(), function.programType(type) ?: return emptyList())
        }

        val lambdas = function.signature.lambdas.map { lambda ->
            programLambda(lambda) { function.typeArgument(it) } ?: return emptyList()
        }

        val passed = values.map { CodeBlock.of("%N", it) }

        val argument = when {
            model != null -> CodeBlock.of(
                "%T(%L)",
                model.model.createNestedClassId(Shuttle.Adapter.transferName).className(),
                passed.joinToCode()
            )

            else -> passed.singleOrNull()
        }

        val output = function.signature.output

        val returns = if (output.classId == StandardClassIds.Unit) {
            UNIT
        } else {
            function.programType(output, export = true) ?: return emptyList()
        }

        val body = programBody(
            property = ClientServiceNames.property(function.name, function.key).asString(),
            argument = argument,
            output = function.output,
            wrapped = function.models?.output != null,
            lambdas = lambdas.map { it.second },
            adapters = adapters
        )

        return listOf(
            ApiProgram(
                name = ClientServiceNames.program(function.name).asString(),
                receiver = null,
                parameters = function.adapterParameters() + values + lambdas.map { it.first },
                returns = returns,
                body = body,
                typeVariables = function.typeVariables(),
                annotations = listOfNotNull(suspending(function))
            )
        )
    }

    // T, then its reference TReference, for each type parameter.
    private fun ServiceFunction.typeVariables(): List<TypeVariableName> =
        signature.typeParameters.flatMap { parameter ->
            val name = parameter.name
            listOf(TypeVariableName(name.asString()), ServiceType.Generic(name).reference())
        }

    // The adapter of each type argument, like t: TransferAdapter<T, TReference>.
    private fun ServiceFunction.adapterParameters(): List<ParameterSpec> =
        signature.typeParameters.map { parameter ->
            val name = parameter.name
            val value = TypeVariableName(name.asString())
            val reference = ServiceType.Generic(name).reference()
            val transfer = Shuttle.Adapter.TransferAdapter.classId.className()

            ParameterSpec(adapterName(name), transfer.parameterizedBy(value, reference))
        }

    // Named like its type parameter, unless a parameter of the function already is.
    private fun ServiceFunction.adapterName(parameter: Name): String {
        val name = parameter.asString().replaceFirstChar(Char::lowercaseChar)
        val taken = signature.parameters.any { it.first.asString() == name }

        return if (taken) "${name}Adapter" else name
    }

    // The reference of a value of a type parameter and its adapter, GenericAdapter(t). Null for any
    // other type, or for a nullable type parameter, which only a synthesized model holds.
    private fun ServiceFunction.typeArgument(type: SignatureType): Pair<TypeName, CodeBlock>? {
        val name = type.parameter?.takeIf { !type.nullable } ?: return null
        val generic = Shuttle.Adapter.genericAdapter.className()

        val adapter = CodeBlock.of("%T(%N)", generic, adapterName(name))

        return ServiceType.Generic(name).reference() to adapter
    }

    // The adapters GenericFunction.invocable takes: those of the input, as import adapter and
    // descriptor, then that of the output. A direct call unwraps a synthesized output, a program
    // reads its value.
    private fun ServiceFunction.invocableAdapters(direct: Boolean): CodeBlock? {
        val adapters = mutableListOf<CodeBlock>()
        val input = models?.input
        val plain = signature.values.singleOrNull()?.second

        val inputAdapter = when {
            input != null -> modelAdapter(input)
            plain != null -> plainAdapter(plain) ?: return null
            else -> null
        }

        inputAdapter?.let { adapters += listOf(it, it) }

        val output = models?.output
        val unwrapped = Shuttle.Client.Adapter.ValueExportAdapter.classId.className()

        val outputAdapter = when {
            output != null && direct -> CodeBlock.of(
                "%T(%L) { it.%N }",
                unwrapped,
                modelAdapter(output),
                ClientServiceNames.value.asString()
            )

            output != null -> modelAdapter(output)
            signature.output.classId == StandardClassIds.Unit -> null
            else -> plainAdapter(signature.output) ?: return null
        }

        outputAdapter?.let { adapters += it }
        return adapters.joinToCode()
    }

    // Model.Adapter(GenericAdapter(t)) for a synthesized model holding type parameters, its
    // companion otherwise.
    private fun ServiceFunction.modelAdapter(model: SignatureModel): CodeBlock {
        if (model.typeParameters.isEmpty()) {
            return CodeBlock.of("%T", model.model.className())
        }

        val generic = Shuttle.Adapter.genericAdapter.className()

        val arguments = model.typeParameters.map { name ->
            CodeBlock.of("%T(%N)", generic, adapterName(name))
        }

        return CodeBlock.of(
            "%T.%N(%L)",
            model.model.className(),
            Shuttle.Adapter.adapterName.asString(),
            arguments.joinToCode()
        )
    }

    // GenericAdapter(t) for a type parameter, the adapter of a builtin or composite otherwise.
    private fun ServiceFunction.plainAdapter(type: SignatureType): CodeBlock? =
        typeArgument(type)?.second ?: exportAdapter(type)

    // The reference a program holds for a value of a generic function: TReference for a type
    // parameter, inside the collections and generic models holding one, the twin of any other.
    private fun ServiceFunction.programType(
        type: SignatureType,
        export: Boolean = false
    ): TypeName? {
        val reference = programReference(type, export) ?: return null
        val optional = Shuttle.Reference.optional.className()

        return if (type.nullable) optional.parameterizedBy(reference) else reference
    }

    private fun ServiceFunction.programReference(type: SignatureType, export: Boolean): TypeName? {
        type.parameter?.let { return ServiceType.Generic(it).reference() }

        if (!type.holdsTypeParameter) {
            val twin = if (export) FunctionOutputTwin else FunctionInputTwin
            val nonNull = SignatureType(type.classId, nullable = false, type.arguments)
            val field = twin.field(nonNull.wire(), session) as? TwinField.Mapped

            return field?.type?.typeName(session)
        }

        val arguments = type.arguments.map { programType(it, export) ?: return null }

        val container = when (type.classId) {
            StandardClassIds.List, StandardClassIds.Collection, StandardClassIds.Iterable -> {
                Shuttle.Reference.list
            }

            StandardClassIds.Set -> Shuttle.Reference.set

            else -> {
                val model = ServiceType.model(type.classId, session)
                if (export) model.export else model.import
            }
        }

        return container.className().parameterizedBy(arguments)
    }

    // The Kotlin type a direct call takes or returns: T for a type parameter, as declared.
    private fun SignatureType.valueTypeName(): TypeName {
        parameter?.let { return TypeVariableName(it.asString()).copy(nullable = nullable) }

        if (!holdsTypeParameter) {
            return wire().typeName(session)
        }

        val arguments = arguments.map { it.valueTypeName() }
        return classId.className().parameterizedBy(arguments).copy(nullable = nullable)
    }

    // Whether the type is comparable with itself, like Kotlin's Comparable<Type>.
    private fun ClassId.comparable(): Boolean {
        val type = constructClassLikeType()
        val comparable = StandardClassIds.Comparable.constructClassLikeType(arrayOf(type))

        return type.isSubtypeOf(comparable, session)
    }

    // TypeObjects, the objects of a hierarchy in the DSL package.
    private fun sealedObjectsName(type: ClassId): MemberName = MemberName(
        ClientServiceNames.dsl(clientService).asString(),
        type.relativeClassName.pathSegments().joinToString("") { it.asString() } + "Objects"
    )

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun contexts(scoped: Boolean): List<ContextParameter> = listOfNotNull(
        ContextParameter(ClientServiceNames.providerContext.asString(), provider),
        ContextParameter(ClientServiceNames.scopeContext.asString(), scope).takeIf { scoped }
    )

    // provider[Service], the stub of the client service
    private fun implementation(source: String): CodeBlock =
        CodeBlock.of("%N[%T]", source, serviceName)

    // The constructor parameters of a twin, or null when they cannot be read. A synthesized input
    // is read from the signature, its defaulted fields nullable and defaulting to null.
    private fun fields(twin: ClassId): List<ParameterSpec>? {
        synthesizedFields[twin]?.let { return it }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(twin) as? FirClassSymbol<*>
            ?: return null

        val constructor = symbol.primaryConstructorIfAny(session) ?: return null

        return constructor.valueParameterSymbols.map { parameter ->
            ParameterSpec(parameter.name.asString(), parameter.resolvedReturnType.typeName(session))
        }
    }

    // A field passed to its twin. A left out defaulted field is Null, a given one Optional.
    private fun argument(field: ParameterSpec): CodeBlock = if (field.defaultValue == null) {
        CodeBlock.of("%N", field)
    } else {
        CodeBlock.of("%N?.let { Optional(it) } ?: Null", field)
    }

    // A vararg parameter takes the references of its elements, like Kotlin's, which become the
    // array its input holds. An empty one of builtins gets the type of its elements from their
    // adapter.
    private fun ServiceFunction.programParameter(
        field: ParameterSpec
    ): Pair<ParameterSpec, CodeBlock> {
        val element = varargElement(field) ?: return field to argument(field)
        val array = signature.parameters.first { it.first.asString() == field.name }.second
        val type = array.varargElement

        return varargParameter(field.name, element, builtinAdapter(type.classId, type.nullable))
    }

    // vararg name: Element, passed as scope.varargOf(name, adapter), the adapter giving the type of
    // the elements of an empty one.
    private fun varargParameter(
        name: String,
        element: TypeName,
        adapter: CodeBlock?
    ): Pair<ParameterSpec, CodeBlock> {
        val elements = ParameterSpec.builder(name, element, KModifier.VARARG).build()
        val scope = ClientServiceNames.scopeContext.asString()
        val varargOf = Shuttle.Client.Adapter.varargOf
        val member = MemberName(varargOf.packageName.asString(), varargOf.callableName.asString())

        val argument = when (adapter) {
            null -> CodeBlock.of("%N.%M(%N)", scope, member, elements)
            else -> CodeBlock.of("%N.%M(%N, %L)", scope, member, elements, adapter)
        }

        return elements to argument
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
