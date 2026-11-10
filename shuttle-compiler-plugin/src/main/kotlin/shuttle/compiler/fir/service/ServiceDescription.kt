package shuttle.compiler.fir.service

import shuttle.compiler.Shuttle.Annotation.HandleBinding as HandleBindingAnnotation
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassId
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.UnresolvedExpressionTypeAccess
import org.jetbrains.kotlin.fir.expressions.impl.FirResolvedArgumentList
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension.TypeResolveService
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.classIdIn
import shuttle.compiler.fir.classLiteral
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.faultParent
import shuttle.compiler.fir.isAbstractModel
import shuttle.compiler.fir.service.FunctionKind.Factory
import shuttle.compiler.Shuttle.Annotation.Composite as CompositeAnnotation
import shuttle.compiler.Shuttle.Annotation.Function as FunctionAnnotation
import shuttle.compiler.Shuttle.Annotation.FunctionTransfer as FunctionTransferAnnotation
import shuttle.compiler.Shuttle.Annotation.Inline as InlineAnnotation
import shuttle.compiler.Shuttle.Annotation.Lambda as LambdaAnnotation
import shuttle.compiler.Shuttle.Annotation.Property as PropertyAnnotation
import shuttle.compiler.Shuttle.Annotation.ResourceBinding as ResourceBindingAnnotation
import shuttle.compiler.Shuttle.Annotation.ServerService as ServerServiceAnnotation
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

// How a function input or output is passed: nothing, a builtin, a model with its twins, a
// resource the server keeps, or a composite crossing as its transfer.
internal sealed interface ServiceType {

    data object None : ServiceType

    data class Builtin(val value: ClassId, val reference: ClassId) : ServiceType

    // A transfer model has a single twin for both directions.
    data class Model(val model: ClassId, val transfer: Boolean) : ServiceType {

        val import: ClassId
            get() = twin(Shuttle.Adapter.importName)

        val export: ClassId
            get() = twin(Shuttle.Adapter.exportName)

        private fun twin(name: Name): ClassId =
            model.createNestedClassId(if (transfer) Shuttle.Adapter.transferName else name)
    }

    // The client holds a handle, the server the resource itself.
    data class Resource(val type: ClassId) : ServiceType

    // An object the server owns. Only programs hold it, it never leaves the server.
    data class Handle(val type: ClassId) : ServiceType

    // Both sides hold the value itself, its mapper turns it into a transfer and back.
    data class Composite(val type: ClassId, val mapper: ClassId) : ServiceType

    companion object {

        private val Builtins = KotlinBuiltins.indices.associate { index ->
            val value = KotlinBuiltins[index]
            value to Builtin(value, Shuttle.Reference.builtins[index])
        }

        fun of(
            classId: ClassId,
            resources: List<ClassId>,
            handles: List<ClassId>,
            composites: Map<ClassId, ClassId>,
            session: FirSession
        ): ServiceType = when (classId) {
            StandardClassIds.Unit -> None
            in resources -> Resource(classId)
            in handles -> Handle(classId)
            in composites -> Composite(classId, composites.getValue(classId))
            else -> Builtins[classId] ?: model(classId, session)
        }

        fun model(classId: ClassId, session: FirSession): Model {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            val transfer = symbol?.hasAnnotation(FunctionTransferAnnotation.classId, session)

            return Model(classId, transfer == true)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

// A function of the service, or of the type that receives it.
// A factory has its composite as receiver, though its input does not start with it.
// The object receiver crosses nothing: an object like Clock.System, or a composite's companion
// for a factory. The server receives it like Kotlin, as the receiver of its function.
internal class ServiceFunction(
    val receiver: ClassId?,
    val name: Name,
    val input: ServiceType,
    val output: ServiceType,
    val suspend: Boolean,
    val kind: FunctionKind,
    val operator: Boolean = false,
    val flow: Boolean = false,
    val objectReceiver: ClassId? = null,
    val namedReceiver: ClassId? = null
)

// A function the client service writes with the program DSL. The server never sees it.
// An extension has the type it is called on as receiver.
internal class ServiceInline(
    val receiver: ClassId?,
    val name: Name,
    val input: ServiceType,
    val output: ServiceType,
    val lambdas: List<ServiceLambda>,
    val extension: Boolean
)

internal class ServiceLambda(
    val name: Name,
    val input: ServiceType,
    val output: ServiceType
)

// How programs call a function. An extension is called on its input, or on the first field of
// its input model. A property is read on its input. A factory is called on its composite's
// companion and creates it.
internal sealed interface FunctionKind {

    data object Regular : FunctionKind

    data object Extension : FunctionKind

    data object Property : FunctionKind

    data class Factory(val composite: ClassId) : FunctionKind
}

// A fault model, its parent fault, and whether it is an abstract group.
internal class ServiceFault(
    val name: Name,
    val model: ClassId,
    val parent: ClassId?,
    val abstract: Boolean
) {

    // Programs only catch an abstract fault, they also create a concrete one.
    fun catchable(): ClassId =
        if (abstract) Shuttle.Client.Fault.catchable else Shuttle.Client.Fault.concreteCatchable
}

// The resources, handles and composites, by type with their mapper, are those of the service and
// of the services it depends on. The declared ones are the service's own.
internal class ServiceDescription(
    val functions: List<ServiceFunction>,
    val inlines: List<ServiceInline>,
    val faults: List<ServiceFault>,
    val resources: List<ClassId>,
    val declaredResources: List<ClassId>,
    val handles: List<ClassId>,
    val declaredHandles: List<ClassId>,
    val composites: Map<ClassId, ClassId>,
    val declaredComposites: Map<ClassId, ClassId>,
    val dependencies: List<ClassId>
)

// The names of a service's functions and faults.
// They are readable before annotation arguments are resolved.
internal class ServiceNames(val functions: List<Name>, val faults: List<Name>) {

    companion object {

        // The function Shuttle generates for every resource.
        val close = Name.identifier("close")

        val throwable = Name.identifier("throwable")
        val model = Name.identifier("model")
        val cause = Name.identifier("cause")

        // The interface nested in every service, matching throwables to its concrete faults.
        // Client and server services implement it, so its matchers can be written once.
        fun faults(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Faults"))
    }
}

// The id of the service a client or server service names in its annotation, read as written.
internal fun FirClassSymbol<*>.implementedServiceId(session: FirSession): ClassId? {
    val annotations = listOf(
        Shuttle.Annotation.ServerService.classId,
        Shuttle.Annotation.ClientService.classId
    )

    return annotations.firstNotNullOfOrNull { annotation ->
        annotationClasses(
            annotation = annotation,
            argument = Shuttle.Annotation.ServerService.service,
            position = 0,
            session = session
        ).singleOrNull()
    }
}

// The Faults interface of the service a client or server service names, in the supertype phase.
internal fun TypeResolveService.faults(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): ConeKotlinType? {
    val service = classLiteral(
        declaration = declaration,
        annotation = annotation,
        argument = Shuttle.Annotation.ServerService.service,
        position = 0,
        session = session
    )

    return service?.classId?.let { ServiceNames.faults(it).constructClassLikeType() }
}

// The service a client or server service names in its annotation.
internal fun FirClassSymbol<*>.serviceSymbol(session: FirSession): FirClassLikeSymbol<*>? {
    val service = implementedServiceId(session) ?: return null

    return session.symbolProvider.getClassLikeSymbolByClassId(service)
        ?.takeIf { it.hasAnnotation(ServiceAnnotation.classId, session) }
}

internal fun FirClassSymbol<*>.implementedService(session: FirSession): ServiceDescription? =
    serviceSymbol(session)?.serviceDescription(session)

// Names are string literals, readable even when the class literals are not resolved yet.
internal fun FirClassSymbol<*>.implementedServiceNames(session: FirSession): ServiceNames? =
    serviceSymbol(session)?.serviceNames(session)

internal fun FirClassLikeSymbol<*>.serviceNames(session: FirSession): ServiceNames? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null

    val entries = buildList {
        addAll(service.elements(ServiceAnnotation.functions, position = 1))
        addAll(service.elements(ServiceAnnotation.extensions, position = 2))
        addAll(service.elements(ServiceAnnotation.properties, position = 3))
        service.compositeTypes().flatMapTo(this) { it.compositeFactories() }
    }

    val functions = entries
        .mapNotNull { it.string(FunctionAnnotation.name, position = 0) }
        .map(Name::identifier)

    val faults = service.elements(ServiceAnnotation.faults, position = 7)
        .mapNotNull { it.className() }
        .map(::faultName)

    return ServiceNames(functions, faults)
}

// Annotations are read as written, their class literals resolved in the file declaring them.
// Resolving their arguments would break the IDE, which resolves declarations lazily.
// A dependency cycle stops at the service seen first.
internal fun FirClassLikeSymbol<*>.serviceDescription(
    session: FirSession,
    visited: Set<ClassId> = emptySet()
): ServiceDescription? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null
    val file = declaringFile()

    val dependencies = service.elements(ServiceAnnotation.dependencies, position = 8)
        .mapNotNull { it.classIdIn(file) }

    val ownResources = service.elements(ServiceAnnotation.resources, position = 5)
        .mapNotNull { it.classIdIn(file) }

    val ownHandles = service.elements(ServiceAnnotation.handles, position = 9)
        .mapNotNull { it.classIdIn(file) }

    val compositeTypes = service.compositeTypes()

    val ownComposites = compositeTypes.mapNotNull { composite ->
        val type = composite.classLiteral(CompositeAnnotation.type, position = 0, file)
        val mapper = composite.classLiteral(CompositeAnnotation.mapper, position = 1, file)

        if (type == null || mapper == null) null else type to mapper
    }.toMap()

    val dependencyDescriptions = dependencies.filter { it !in visited }.mapNotNull { dependency ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(dependency)
        symbol?.serviceDescription(session, visited + classId)
    }

    // Every service may use the core composites, every environment holds the core service.
    val coreComposites = if (classId == Shuttle.Service.core) {
        emptyMap()
    } else {
        val core = session.symbolProvider.getClassLikeSymbolByClassId(Shuttle.Service.core)
        core?.serviceDescription(session, visited + classId)?.declaredComposites.orEmpty()
    }

    val resources = ownResources + dependencyDescriptions.flatMap { it.resources }
    val handles = ownHandles + dependencyDescriptions.flatMap { it.handles }

    val serviceComposites = dependencyDescriptions.fold(ownComposites) { all, description ->
        all + description.composites
    }

    val composites = coreComposites + serviceComposites
    val types = ServiceTypes(session, resources, handles, composites)

    val functions = service.elements(ServiceAnnotation.functions, position = 1)
        .mapNotNull { it.serviceFunction(Regular, file, types) }

    val extensions = service.elements(ServiceAnnotation.extensions, position = 2)
        .mapNotNull { it.serviceFunction(Extension, file, types) }

    val properties = service.elements(ServiceAnnotation.properties, position = 3)
        .mapNotNull { it.serviceProperty(file, types) }

    val inlines = service.elements(ServiceAnnotation.inlines, position = 4)
        .mapNotNull { it.serviceInline(file, types) }

    val factories = compositeTypes.flatMap { type ->
        val composite = type.classLiteral(CompositeAnnotation.type, position = 0, file)
            ?: return@flatMap emptyList()

        type.compositeFactories().mapNotNull {
            it.serviceFunction(Factory(composite), file, types)
        }
    }

    val faults = service.elements(ServiceAnnotation.faults, position = 7)
        .mapNotNull { it.serviceFault(session, file) }

    return ServiceDescription(
        functions = buildList {
            addAll(functions)
            addAll(extensions)
            addAll(properties)
            addAll(factories)
        },
        inlines = inlines,
        faults = faults,
        resources = resources,
        declaredResources = ownResources,
        handles = handles,
        declaredHandles = ownHandles,
        composites = composites,
        declaredComposites = ownComposites,
        dependencies = dependencies
    )
}

///////////////////////////////////////////////////////////////////////////
// Resource bindings
///////////////////////////////////////////////////////////////////////////

// The concrete types a server service binds resource markers to, its dependencies' included.
// A dependency cycle stops at the server service seen first.
internal fun FirClassLikeSymbol<*>.resourceBindings(session: FirSession): Map<ClassId, ClassId> =
    bindings(session, emptySet(), ::ownResourceBindings)

// The concrete types a server service binds handle markers to, its dependencies' included.
internal fun FirClassLikeSymbol<*>.handleBindings(session: FirSession): Map<ClassId, ClassId> =
    bindings(session, emptySet(), ::ownHandleBindings)

private fun FirClassLikeSymbol<*>.bindings(
    session: FirSession,
    visited: Set<ClassId>,
    listed: (FirExpression, FirFile?) -> List<Pair<ClassId, ClassId>>
): Map<ClassId, ClassId> {
    val serverService = annotation(ServerServiceAnnotation.classId, session) ?: return emptyMap()
    val own = listed(serverService, declaringFile()).toMap()

    val dependencies = annotationClasses(
        annotation = ServerServiceAnnotation.classId,
        argument = ServerServiceAnnotation.dependencies,
        position = 1,
        session = session
    )

    return dependencies.filter { it !in visited }.fold(own) { all, dependency ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(dependency)
        symbol?.bindings(session, visited + classId, listed).orEmpty() + all
    }
}

// The bindings a server service lists itself, in order, duplicates included.
internal fun FirClassLikeSymbol<*>.listedResourceBindings(
    session: FirSession
): List<Pair<ClassId, ClassId>> {
    val serverService = annotation(ServerServiceAnnotation.classId, session) ?: return emptyList()
    return ownResourceBindings(serverService, declaringFile())
}

// The handle bindings a server service lists itself, in order, duplicates included.
internal fun FirClassLikeSymbol<*>.listedHandleBindings(
    session: FirSession
): List<Pair<ClassId, ClassId>> {
    val serverService = annotation(ServerServiceAnnotation.classId, session) ?: return emptyList()
    return ownHandleBindings(serverService, declaringFile())
}

private fun ownHandleBindings(
    serverService: FirExpression,
    file: FirFile?
): List<Pair<ClassId, ClassId>> = serverService
    .elements(ServerServiceAnnotation.handles, position = 3)
    .mapNotNull { binding ->
        val handle = binding.classLiteral(HandleBindingAnnotation.handle, 0, file)
        val type = binding.classLiteral(HandleBindingAnnotation.type, 1, file)

        if (handle == null || type == null) null else handle to type
    }

private fun ownResourceBindings(
    serverService: FirExpression,
    file: FirFile?
): List<Pair<ClassId, ClassId>> = serverService
    .elements(ServerServiceAnnotation.resources, position = 2)
    .mapNotNull { binding ->
        val resource = binding.classLiteral(ResourceBindingAnnotation.resource, 0, file)
        val type = binding.classLiteral(ResourceBindingAnnotation.type, 1, file)

        if (resource == null || type == null) null else resource to type
    }

///////////////////////////////////////////////////////////////////////////
// Dependencies
///////////////////////////////////////////////////////////////////////////

// The classes of an annotation argument of a declaration, which may come from another file.
// A vararg argument is several arguments as written.
internal fun FirClassLikeSymbol<*>.annotationClasses(
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession,
    vararg: Boolean = false
): List<ClassId> {
    val call = annotation(annotation, session) ?: return emptyList()
    val file = declaringFile()
    val unresolved = call.argumentMapping.mapping.isEmpty()

    val expressions = if (vararg && unresolved) {
        val arguments = (call as? FirCall)?.argumentList?.arguments.orEmpty()
        arguments.filter { it !is FirNamedArgumentExpression }.drop(position)
    } else {
        when (val value = call.rawArgument(argument, position)) {
            null -> emptyList()
            is FirCollectionLiteral -> value.argumentList.arguments
            is FirVarargArgumentsExpression -> value.arguments
            else -> listOf(value)
        }
    }

    return expressions.mapNotNull { it.classIdIn(file) }
}

// The client or server services an environment lists, then those they depend on, each once.
internal fun FirSession.withDependencies(
    listed: List<ClassId>,
    annotation: ClassId
): List<ClassId> {
    val services = linkedSetOf<ClassId>()
    val pending = ArrayDeque(listed)

    while (pending.isNotEmpty()) {
        val classId = pending.removeFirst()

        if (!services.add(classId)) {
            continue
        }

        val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) ?: continue
        pending += symbol.annotationClasses(
            annotation = annotation,
            argument = ImplementationDependencies,
            position = 1,
            session = this
        )
    }

    return services.toList()
}

// The dependencies argument, the same in @ClientService and @ServerService.
private val ImplementationDependencies = Shuttle.Annotation.ClientService.dependencies

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

// Reads the types of functions with the resources and composites the service sees.
// An object, like Clock.System, crosses nothing. It is only a receiver. Unit receives nothing.
private class ServiceTypes(
    val session: FirSession,
    private val resources: List<ClassId>,
    private val handles: List<ClassId>,
    private val composites: Map<ClassId, ClassId>
) {

    fun of(classId: ClassId): ServiceType = if (isObject(classId)) {
        None
    } else {
        ServiceType.of(classId, resources, handles, composites, session)
    }

    fun isObject(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        val kind = (symbol as? FirRegularClassSymbol)?.classKind

        return kind == ClassKind.OBJECT && classId != StandardClassIds.Unit
    }

    // Read as declared, resolving it could re-enter the phase asking for it.
    @OptIn(SymbolInternals::class)
    fun companion(classId: ClassId): ClassId? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        return (symbol as? FirRegularClassSymbol)?.companionObjectSymbol?.classId
    }
}

private fun FirExpression.serviceFunction(
    kind: FunctionKind,
    file: FirFile?,
    types: ServiceTypes
): ServiceFunction? {
    val name = string(FunctionAnnotation.name, position = 0) ?: return null
    val input = classLiteral(FunctionAnnotation.input, position = 1, file) ?: return null
    val output = classLiteral(FunctionAnnotation.output, position = 2, file) ?: return null
    val inputType = types.of(input)

    // Unit when not named, like an omitted argument.
    val named = classLiteral(FunctionAnnotation.receiver, position = 6, file)
        ?.takeIf { it != StandardClassIds.Unit }

    val receiver = when (kind) {
        Regular -> null
        Extension, Property -> when {
            named != null -> named
            types.isObject(input) -> input
            else -> inputType.leading(types.session)
        }

        is Factory -> kind.composite
    }

    val objectReceiver = when (kind) {
        is Factory -> types.companion(kind.composite)
        else -> receiver?.takeIf(types::isObject)
    }

    return ServiceFunction(
        receiver = receiver,
        name = Name.identifier(name),
        input = inputType,
        output = types.of(output),
        suspend = boolean(FunctionAnnotation.suspend, position = 3) ?: false,
        kind = kind,
        operator = boolean(FunctionAnnotation.operator, position = 4) ?: false,
        flow = boolean(FunctionAnnotation.flow, position = 5) ?: false,
        objectReceiver = objectReceiver,
        namedReceiver = named
    )
}

// An extension is called on its input, or on the first field of its input model.
private fun FirExpression.serviceInline(file: FirFile?, types: ServiceTypes): ServiceInline? {
    val name = string(InlineAnnotation.name, position = 0) ?: return null
    val input = classLiteral(InlineAnnotation.input, position = 1, file) ?: return null
    val output = classLiteral(InlineAnnotation.output, position = 2, file) ?: return null
    val extension = boolean(InlineAnnotation.extension, position = 4) ?: false
    val inputType = types.of(input)

    val lambdas = elements(InlineAnnotation.lambdas, position = 3).mapNotNull { lambda ->
        val lambdaName = lambda.string(LambdaAnnotation.name, position = 0)
            ?: return@mapNotNull null

        // Both default to Unit, so a missing literal is Unit.
        val lambdaInput = lambda.classLiteral(LambdaAnnotation.input, position = 1, file)
        val lambdaOutput = lambda.classLiteral(LambdaAnnotation.output, position = 2, file)

        ServiceLambda(
            name = Name.identifier(lambdaName),
            input = lambdaInput?.let(types::of) ?: None,
            output = lambdaOutput?.let(types::of) ?: None
        )
    }

    return ServiceInline(
        receiver = if (extension) inputType.leading(types.session) else null,
        name = Name.identifier(name),
        input = inputType,
        output = types.of(output),
        lambdas = lambdas,
        extension = extension
    )
}

// A property takes its receiver as input, and nothing else.
private fun FirExpression.serviceProperty(file: FirFile?, types: ServiceTypes): ServiceFunction? {
    val name = string(PropertyAnnotation.name, position = 0) ?: return null
    val receiver = classLiteral(PropertyAnnotation.receiver, position = 1, file) ?: return null
    val output = classLiteral(PropertyAnnotation.output, position = 2, file) ?: return null
    val input = types.of(receiver)

    return ServiceFunction(
        receiver = receiver.takeIf { types.isObject(it) || input != None },
        name = Name.identifier(name),
        input = input,
        output = types.of(output),
        suspend = false,
        kind = Property,
        objectReceiver = receiver.takeIf(types::isObject)
    )
}

///////////////////////////////////////////////////////////////////////////
// Inline functions
///////////////////////////////////////////////////////////////////////////

// A parameter of an inline function or of its lambdas. Only a builtin may be nullable.
internal class InlineValue(val name: Name, val type: ServiceType, val nullable: Boolean)

// The parameters an inline input or a lambda input gives: the value itself, or each field of a
// model. A handle field stands for its resource. Null when one of them has no reference.
internal fun ServiceType.inlineValues(
    service: ServiceDescription,
    session: FirSession
): List<InlineValue>? {
    if (this !is Model || isGeneric) {
        val value = InlineValue(ClientServiceNames.value, this, nullable = false)
        return if (this == None) emptyList() else listOf(value)
    }

    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>
    val constructor = symbol?.primaryConstructorIfAny(session) ?: return null

    return constructor.valueParameterSymbols.map { parameter ->
        val type = parameter.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType
            ?: return null

        val classId = type.lookupTag.classId
        val handled = classId == Shuttle.Resource.handle || classId == Shuttle.Handle.serverHandle
        val marker = type.typeArguments.singleOrNull()?.type?.classId

        val value = when {
            handled && marker != null && classId == Shuttle.Resource.handle -> {
                ServiceType.Resource(marker)
            }

            handled && marker != null -> ServiceType.Handle(marker)
            handled -> return null

            else -> ServiceType.of(
                classId = classId,
                resources = service.resources,
                handles = service.handles,
                composites = service.composites,
                session = session
            )
        }

        val supported = value.isInlineOutput && value != None &&
                (!type.isMarkedNullable || value is Builtin || value.isGeneric)

        if (!supported) {
            return null
        }

        InlineValue(parameter.name, value, type.isMarkedNullable)
    }
}

// Programs hold a reference for anything but a model, or the type parameter.
internal val ServiceType.isInlineOutput: Boolean
    get() = this !is Model || isGeneric

// The AnyValue marker, the type parameter of an inline function.
internal val ServiceType.isGeneric: Boolean
    get() = this is Model && model == Shuttle.Annotation.AnyValue.classId

// Whether the type parameter appears in the input, its fields, the output or a lambda.
internal fun ServiceInline.isGeneric(service: ServiceDescription, session: FirSession): Boolean {
    val types = listOf(input, output) + lambdas.flatMap { listOf(it.input, it.output) }

    return types.any { type ->
        type.isGeneric || type.inlineValues(service, session).orEmpty().any { it.type.isGeneric }
    }
}

// The input itself, or the class of the first field of an input model, nullable like Kotlin's
// String?.isNullOrEmpty(). A resource or server handle field stands for its marker, never
// nullable.
private fun ServiceType.leading(session: FirSession): ClassId? = when (this) {
    None -> null
    is Builtin -> value
    is Resource -> type
    is Handle -> type
    is Composite -> type
    is Model -> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model)
        val constructor = (symbol as? FirClassSymbol<*>)?.primaryConstructorIfAny(session)
        val first = constructor?.valueParameterSymbols?.firstOrNull()?.resolvedReturnType
        val type = first?.fullyExpandedType(session) as? ConeClassLikeType

        when {
            type == null -> null
            type.classId !in HandleTypes -> type.classId
            type.isMarkedNullable -> null
            else -> type.typeArguments.single().type?.classId
        }
    }
}

// The modality is read raw, the fault may not have its status resolved yet.
private fun FirExpression.serviceFault(
    session: FirSession,
    file: FirFile?
): ServiceFault? {
    val model = classIdIn(file) ?: return null
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

    return ServiceFault(
        name = faultName(model.shortClassName),
        model = model,
        parent = symbol?.faultParent(session)?.classId,
        abstract = symbol?.isAbstractModel == true
    )
}

// A fault is named after its class, like `paymentRefused` for PaymentRefused.
// A leading acronym is lowered like Kotlin does, `sqLiteException` for SQLiteException.
internal fun faultName(className: Name): Name {
    val name = className.asString()
    val capitals = name.takeWhile(Char::isUpperCase).length

    // The last capital of an acronym starts the next word.
    val lowered = if (capitals > 1 && capitals < name.length) capitals - 1 else capitals

    return Name.identifier(name.take(lowered).lowercase() + name.drop(lowered))
}

// The class name of a class literal, readable before the literal is resolved.
private fun FirExpression.className(): Name? {
    val argument = (this as? FirGetClassCall)?.argument ?: return null

    return when (argument) {
        is FirResolvedQualifier -> argument.qualifierSymbol?.classId?.shortClassName
        is FirQualifiedAccessExpression -> (argument.calleeReference as? FirNamedReference)?.name
        else -> classLiteral()?.shortClassName
    }
}

// The annotation as written. Shuttle's annotations resolve with the compiler required ones, so
// reading them never resolves a declaration further than an early phase allows.
private fun FirClassLikeSymbol<*>.annotation(
    classId: ClassId,
    session: FirSession
): FirAnnotation? = resolvedCompilerAnnotationsWithClassIds.firstOrNull { annotation ->
    annotation.toAnnotationClassId(session) == classId
}

// The Composite entries of a service, whose factories create the composite.
private fun FirExpression.compositeTypes(): List<FirExpression> =
    elements(ServiceAnnotation.composites, position = 6)

private fun FirExpression.compositeFactories(): List<FirExpression> =
    elements(CompositeAnnotation.factories, position = 2)

// An argument by name, or by position while a source annotation is not resolved yet.
// Once resolved, only the mapping tells the arguments apart, their positions no longer match.
private fun FirExpression.rawArgument(name: Name, position: Int): FirExpression? {
    if (this is FirAnnotation && argumentMapping.mapping.isNotEmpty()) {
        return argumentMapping.mapping[name]
    }

    val argumentList = (this as? FirCall)?.argumentList ?: return null

    if (argumentList is FirResolvedArgumentList) {
        val argument = argumentList.mapping.entries.firstOrNull { it.value.name == name }?.key
        return (argument as? FirNamedArgumentExpression)?.expression ?: argument
    }

    val arguments = argumentList.arguments

    arguments.firstNotNullOfOrNull { argument ->
        (argument as? FirNamedArgumentExpression)?.takeIf { it.name == name }?.expression
    }?.let { return it }

    return arguments.filter { it !is FirNamedArgumentExpression }.getOrNull(position)
}

private fun FirExpression.elements(name: Name, position: Int): List<FirExpression> =
    (rawArgument(name, position) as? FirCollectionLiteral)?.argumentList?.arguments.orEmpty()

private fun FirExpression.string(name: Name, position: Int): String? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? String

private fun FirExpression.boolean(name: Name, position: Int): Boolean? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? Boolean

// A class literal argument, resolved in the scope of the file declaring the annotation.
private fun FirExpression.classLiteral(
    name: Name,
    position: Int,
    file: FirFile?
): ClassId? = rawArgument(name, position)?.classIdIn(file)

@OptIn(UnresolvedExpressionTypeAccess::class)
private fun FirExpression.classLiteral(): ClassId? {
    val call = this as? FirGetClassCall ?: return null

    (call.argument as? FirResolvedQualifier)?.qualifierSymbol?.classId?.let { return it }

    val kClass = call.coneTypeOrNull as? ConeClassLikeType ?: return null
    return (kClass.typeArguments.singleOrNull()?.type as? ConeClassLikeType)?.classId
}

internal fun ClassId.type(vararg arguments: ConeClassLikeType): ConeClassLikeType =
    constructClassLikeType(arrayOf(*arguments))

// The Kotlin type of a function input or output. The client holds a resource by its handle.
internal fun ServiceType.value(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is Builtin -> value.type()
    is Model -> model.type()
    is Resource -> Shuttle.Resource.handle.type(type.type())
    is Handle -> Shuttle.Handle.serverHandle.type(type.type())
    is Composite -> type.type()
}

// What a model holds of a resource or of a handle, which stands for its marker.
private val HandleTypes = setOf(Shuttle.Resource.handle, Shuttle.Handle.serverHandle)

///////////////////////////////////////////////////////////////////////////
// Composites
///////////////////////////////////////////////////////////////////////////

// The composites a module sees, by type with their mapper: those of the services it declares,
// implements or lists in an environment, of the services they depend on, and of the core service.
// Twins have no service of their own, so this is how they tell a composite field.
internal fun FirSession.visibleComposites(): Map<ClassId, ClassId> {
    val declared = predicateBasedProvider.getSymbolsByPredicate(ServiceAnnotation.predicate)
        .filterIsInstance<FirClassLikeSymbol<*>>()
        .map { it.classId }

    // Each side: its implementation annotation, and the environments listing implementations.
    val sides = listOf(
        Triple(
            Shuttle.Annotation.ClientService.predicate,
            Shuttle.Annotation.ClientService.classId,
            Shuttle.Annotation.ClientEnvironment.predicate to
                    Shuttle.Annotation.ClientEnvironment.classId
        ),
        Triple(
            Shuttle.Annotation.ServerService.predicate,
            Shuttle.Annotation.ServerService.classId,
            Shuttle.Annotation.ServerEnvironment.predicate to
                    Shuttle.Annotation.ServerEnvironment.classId
        )
    )

    val implemented = sides.flatMap { (predicate, annotation, environments) ->
        val (environmentPredicate, environment) = environments

        val declaredImplementations = predicateBasedProvider.getSymbolsByPredicate(predicate)
            .filterIsInstance<FirClassLikeSymbol<*>>()
            .map { it.classId }

        val listedImplementations = predicateBasedProvider
            .getSymbolsByPredicate(environmentPredicate)
            .filterIsInstance<FirClassLikeSymbol<*>>()
            .flatMap { symbol ->
                symbol.annotationClasses(
                    annotation = environment,
                    argument = Shuttle.Annotation.ClientEnvironment.services,
                    position = 0,
                    session = this,
                    vararg = true
                )
            }

        val implementing = declaredImplementations + listedImplementations

        withDependencies(implementing, annotation).flatMap { implementation ->
            val symbol = symbolProvider.getClassLikeSymbolByClassId(implementation)

            symbol?.annotationClasses(
                annotation = annotation,
                argument = Shuttle.Annotation.ClientService.service,
                position = 0,
                session = this
            ).orEmpty()
        }
    }

    val services = buildList {
        addAll(declared)
        addAll(implemented)
        add(Shuttle.Service.core)
    }.distinct()

    return services.fold(emptyMap()) { all, service ->
        val symbol = symbolProvider.getClassLikeSymbolByClassId(service)
        all + symbol?.serviceDescription(this)?.composites.orEmpty()
    }
}

// The transfer of a mapper implementing Mapper<Type, Transfer>.
internal fun ClassId.mapperTransfer(session: FirSession): ClassId? {
    val mapper = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>

    val supertype = mapper?.resolvedSuperTypes?.firstOrNull { supertype ->
        supertype.classId == Shuttle.Adapter.Mapper.classId
    }

    return supertype?.typeArguments?.getOrNull(1)?.type?.classId
}

///////////////////////////////////////////////////////////////////////////
// Handles
///////////////////////////////////////////////////////////////////////////

// Whether a value of the type holds a handle, anywhere in its models, collections and maps.
// Only programs pass it, since it never leaves the server.
internal fun ServiceType.holdsHandle(session: FirSession): Boolean = when (this) {
    is Handle -> true
    is Model -> model.holdsHandle(session, emptySet())
    else -> false
}

private fun ClassId.holdsHandle(session: FirSession, visited: Set<ClassId>): Boolean {
    if (this == Shuttle.Handle.serverHandle) {
        return true
    }

    if (this in visited) {
        return false
    }

    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
    val parameters = symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()

    return parameters.any { parameter ->
        parameter.resolvedReturnType.fullyExpandedType(session).holdsHandle(session, visited + this)
    }
}

private fun ConeKotlinType.holdsHandle(session: FirSession, visited: Set<ClassId>): Boolean {
    val classId = classId ?: return false
    val arguments = typeArguments.mapNotNull { it.type }

    return classId.holdsHandle(session, visited) ||
            arguments.any { it.fullyExpandedType(session).holdsHandle(session, visited) }
}
