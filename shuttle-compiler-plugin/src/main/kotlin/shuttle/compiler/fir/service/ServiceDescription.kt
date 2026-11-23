package shuttle.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.moduleData
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import shuttle.compiler.fir.heldFields
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.sealedObjectRoot
import shuttle.compiler.fir.sealedObjects
import shuttle.compiler.Shuttle.Annotation.HandleBinding as HandleBindingAnnotation
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.caches.getValue
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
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
import org.jetbrains.kotlin.fir.symbols.impl.FirEnumEntrySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import java.security.MessageDigest
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance.INVARIANT
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.KotlinPrimitiveArrays
import shuttle.compiler.fir.classIdIn
import shuttle.compiler.fir.classLiteral
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.faultParent
import shuttle.compiler.fir.isCompanion
import shuttle.compiler.fir.isAbstractModel
import shuttle.compiler.fir.namedClassId
import shuttle.compiler.fir.resolveIn
import shuttle.compiler.fir.service.FunctionKind.Factory
import shuttle.compiler.Shuttle.Annotation.Composite as CompositeAnnotation
import shuttle.compiler.Shuttle.Annotation.FunctionTransfer as FunctionTransferAnnotation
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

    // A value of a type parameter of a generic function, of any type the call gives it. The server
    // holds it without knowing its type.
    data class Generic(val parameter: Name) : ServiceType

    // Both sides hold the value itself, its mapper turns it into a transfer and back. The mapper
    // of a sealed hierarchy of objects maps its root, which a subtype crosses as.
    data class Composite(
        val type: ClassId,
        val mapper: ClassId,
        val mapped: ClassId = type
    ) : ServiceType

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

            else -> Builtins[classId]
                ?: ancestor(classId, composites, session)
                ?: automatic(classId, session)
                ?: model(classId, session)
        }

        // A subtype of a composite crosses through the mapper of its closest one.
        private fun ancestor(
            classId: ClassId,
            composites: Map<ClassId, ClassId>,
            session: FirSession
        ): Composite? = session.ancestorMapper(classId, composites)?.let { Composite(classId, it) }

        // An enum or a sealed hierarchy of objects no composite maps crosses as a position.
        private fun automatic(classId: ClassId, session: FirSession): Composite? =
            session.automaticMapper(classId)?.let { mapper ->
                Composite(classId, mapper, session.automaticMapped(classId, mapper))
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
// A function declared in the service body keeps its signature, which the server implements as
// written.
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
    val signature: SignatureFunction,
    val models: SignatureModels? = null
) {

    val key: String
        get() = signature.key

    val source: KtSourceElement?
        get() = signature.source

    val marker: ClassId?
        get() = signature.marker
}

// The models Shuttle synthesizes for a function of the service body whose input or output is not
// a single plain type. Null when that side crosses as it is.
internal class SignatureModels(val input: SignatureModel?, val output: SignatureModel?)

// A synthesized model with the wire types of its fields. An output model wraps one value.
// A defaulted field takes the default its generated function computes. The model of a generic
// function is generic in the type parameters its fields hold, as written.
internal class SignatureModel(
    val model: ClassId,
    val fields: List<Pair<Name, ConeClassLikeType>>,
    val defaults: Map<Name, ServiceDefault> = emptyMap(),
    val written: List<Pair<Name, SignatureType>> = emptyList(),
    val typeParameters: List<Name> = emptyList()
) {

    val value: ConeClassLikeType
        get() = fields.single().second
}

// The function computing the default of a parameter, generated in the Defaults object of the
// service, and the earlier inputs it reads. Those holding a resource or handle are not read,
// neither side has them as declared.
internal class ServiceDefault(
    val parameter: Name,
    val function: CallableId,
    val parameters: List<Name>
)

// A function the client service writes with the program DSL. The server never sees it.
// An extension has the type it is called on as receiver, its first value. The values are null
// when one of them has no reference.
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

// The names of a service's functions, with their keys, and of its faults. Its markers, and the
// names of the functions each declares, the service body's under null. They are readable before
// annotation arguments are resolved.
internal class ServiceNames(
    val functions: List<Pair<Name, String>>,
    val faults: List<Name>,
    val markers: List<ClassId>,
    val members: Map<ClassId?, Set<Name>>
) {

    companion object {

        // The function Shuttle generates for every resource.
        val close = Name.identifier("close")

        // The object holding the functions computing the defaults of the service body.
        fun defaults(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Defaults"))

        // The interface keeping the KDoc of the members of the service.
        fun documentation(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Documentation"))

        // The member of Documentation keeping the KDoc of a function, by its key.
        fun documented(function: Name, key: String): Name = Name.identifier("$function$$key")

        // The default function of a parameter, by the key of its function, like
        // indexOf3fa94c21StartIndex.
        fun default(function: Name, key: String, parameter: Name): Name =
            Name.identifier("$function$key${ClientServiceNames.program(parameter)}")

        // A function as Kotlin tells its overloads apart, written like val Int.half or
        // kotlin/String.indexOf(kotlin/Char,kotlin/Int), hashed to eight hex digits. Generated
        // names carry it, so they never depend on the order of the declarations.
        fun key(canonical: String): String =
            MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
                .take(4)
                .joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }

        // The input fields of the receiver of a function declared in the service body, of the
        // collector of a flow function, and of the value a var property sets.
        val receiver = Name.identifier("receiver")
        val collector = Name.identifier("collector")
        val value = Name.identifier("value")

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
    session.serviceCache.implementations.getValue(this)

// Names are string literals, readable even when the class literals are not resolved yet.
internal fun FirClassSymbol<*>.implementedServiceNames(session: FirSession): ServiceNames? =
    serviceSymbol(session)?.serviceNames(session)

internal fun FirClassLikeSymbol<*>.serviceNames(session: FirSession): ServiceNames? =
    session.serviceCache.names.getValue(this)

internal fun FirClassLikeSymbol<*>.readServiceNames(session: FirSession): ServiceNames? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null
    val file = declaringFile()

    val resources = service.elements(ServiceAnnotation.resources, position = 4)
    val handles = service.elements(ServiceAnnotation.handles, position = 5)
    val markers = (resources + handles).mapNotNull { it.classIdIn(file) }

    val signatures = signatureFunctions(session, markers)
    val functions = signatures.map { it.name to it.key }

    val members = signatures.groupBy { it.marker }.mapValues { (_, declared) ->
        declared.mapTo(mutableSetOf()) { it.name }
    }

    val faults = service.elements(ServiceAnnotation.faults, position = 1)
        .mapNotNull { it.className() }
        .map(::faultName)

    return ServiceNames(functions, faults, markers, members)
}

internal fun FirClassLikeSymbol<*>.serviceDescription(session: FirSession): ServiceDescription? =
    session.serviceCache.descriptions.getValue(this)

// Annotations are read as written, their class literals resolved in the file declaring them.
// Resolving their arguments would break the IDE, which resolves declarations lazily.
// A dependency cycle stops at the service seen first.
// The models synthesized for functions of the service body belong to the client service owning
// the description, the service itself otherwise.
internal fun FirClassLikeSymbol<*>.readServiceDescription(
    session: FirSession,
    visited: Set<ClassId> = emptySet(),
    owner: ClassId = classId
): ServiceDescription? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null
    val file = declaringFile()

    val dependencies = service.elements(ServiceAnnotation.dependencies, position = 2)
        .mapNotNull { it.classIdIn(file) }

    val ownResources = service.elements(ServiceAnnotation.resources, position = 4)
        .mapNotNull { it.classIdIn(file) }

    val ownHandles = service.elements(ServiceAnnotation.handles, position = 5)
        .mapNotNull { it.classIdIn(file) }

    val ownComposites = service.compositeTypes().mapNotNull { composite ->
        val type = composite.classLiteral(CompositeAnnotation.type, position = 0, file)
        val mapper = composite.classLiteral(CompositeAnnotation.mapper, position = 1, file)

        if (type == null || mapper == null) null else type to mapper
    }.toMap()

    val dependencyDescriptions = dependencies.filter { it !in visited }.mapNotNull { dependency ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(dependency)
        symbol?.readServiceDescription(session, visited + classId)
    }

    // Every service may use the stdlib composites, every environment holds the stdlib service.
    val stdlibComposites = if (classId == Shuttle.Stdlib.service) {
        emptyMap()
    } else {
        val stdlib = session.symbolProvider.getClassLikeSymbolByClassId(Shuttle.Stdlib.service)
        stdlib?.serviceDescription(session)?.declaredComposites.orEmpty()
    }

    val resources = ownResources + dependencyDescriptions.flatMap { it.resources }
    val handles = ownHandles + dependencyDescriptions.flatMap { it.handles }

    val serviceComposites = dependencyDescriptions.fold(ownComposites) { all, description ->
        all + description.composites
    }

    val composites = stdlibComposites + serviceComposites
    val types = ServiceTypes(session, resources, handles, composites)

    val inlines = signatureInlines().map { it.serviceInline(types) }

    val faults = service.elements(ServiceAnnotation.faults, position = 1)
        .mapNotNull { it.serviceFault(session, file) }

    val signatures = ClientServiceNames.signatures(owner)
    val markers = ownResources + ownHandles

    val functions = signatureFunctions(session, markers).map { function ->
        function.serviceFunction(types, signatures, classId)
    }

    return ServiceDescription(
        functions = functions,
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
internal fun FirClassLikeSymbol<*>.annotationClasses(
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession,
    vararg: Boolean = false
): List<ClassId> {
    val file = declaringFile()
    val entries = annotationEntries(annotation, argument, position, session, vararg)

    return entries.mapNotNull { it.classIdIn(file) }
}

// The expressions of an annotation argument, as written, like each class literal of an array.
// A vararg argument is several arguments as written.
internal fun FirClassLikeSymbol<*>.annotationEntries(
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession,
    vararg: Boolean = false
): List<FirExpression> {
    val call = annotation(annotation, session) ?: return emptyList()
    val unresolved = call.argumentMapping.mapping.isEmpty()

    if (vararg && unresolved) {
        val arguments = (call as? FirCall)?.argumentList?.arguments.orEmpty()
        return arguments.filter { it !is FirNamedArgumentExpression }.drop(position)
    }

    return when (val value = call.rawArgument(argument, position)) {
        null -> emptyList()
        is FirCollectionLiteral -> value.argumentList.arguments
        is FirVarargArgumentsExpression -> value.arguments
        else -> listOf(value)
    }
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
    val resources: List<ClassId>,
    val handles: List<ClassId>,
    val composites: Map<ClassId, ClassId>
) {

    fun of(classId: ClassId): ServiceType = if (isObject(classId)) {
        None
    } else {
        ServiceType.of(classId, resources, handles, composites, session)
    }

    // A type parameter of a generic function stands for any type.
    fun of(type: SignatureType): ServiceType =
        type.parameter?.let(ServiceType::Generic) ?: of(type.classId)

    fun isObject(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        val kind = (symbol as? FirRegularClassSymbol)?.classKind

        return kind == ClassKind.OBJECT && classId != StandardClassIds.Unit
    }

    fun isCompanion(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        return (symbol as? FirRegularClassSymbol)?.isCompanion == true
    }

    // Read as declared, resolving it could re-enter the phase asking for it.
    @OptIn(SymbolInternals::class)
    fun companion(classId: ClassId): ClassId? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        return (symbol as? FirRegularClassSymbol)?.companionObjectSymbol?.classId
    }
}

// A function or property of the service body. An extension takes its receiver as input, unless
// it is called on an object, which crosses nothing. A factory is called on the companion of the
// composite it creates. An input or output that is not a single plain type crosses through a
// model synthesized in the signatures object, named by function and key. A flow function
// emits into the collector its input ends with, and outputs nothing.
private fun SignatureFunction.serviceFunction(
    types: ServiceTypes,
    signatures: ClassId,
    service: ClassId
): ServiceFunction {
    val session = types.session

    fun SignatureType.wire() = wire(types.resources, types.handles)

    val inputModel = if (isPlainInput(session)) {
        null
    } else {
        val fields = inputFields(session)

        val defaults = fields.filter { it.first in defaulted }.associate { (parameter, _) ->
            val earlier = fields.takeWhile { it.first != parameter }
                .filter { !it.second.holdsMarker(types.resources + types.handles) }
                .map { it.first }

            val function = CallableId(
                ServiceNames.defaults(service),
                ServiceNames.default(name, key, parameter)
            )

            parameter to ServiceDefault(parameter, function, earlier)
        }

        SignatureModel(
            model = ClientServiceNames.signatureInput(signatures, name, key),
            fields = fields.map { (name, type) -> name to type.wire() },
            defaults = defaults,
            written = fields,
            typeParameters = heldTypeParameters(fields.map { it.second })
        )
    }

    // A sealed output is one leaf of its case, a field of the synthesized model.
    val outputSymbol = session.symbolProvider.getClassLikeSymbolByClassId(output.classId)
    val sealedOutput = (outputSymbol as? FirClassSymbol<*>)?.isSealedModel(session) == true

    val outputModel = if (isPlainOutput && !sealedOutput || flow) {
        null
    } else {
        SignatureModel(
            model = ClientServiceNames.signatureOutput(signatures, name, key),
            fields = listOf(ClientServiceNames.value to output.wire()),
            written = listOf(ClientServiceNames.value to output),
            typeParameters = heldTypeParameters(listOf(output))
        )
    }

    val written = receiver?.classId
    val objectReceiver = written?.takeIf(types::isObject)
    val composite = objectReceiver?.takeIf { types.isCompanion(it) }?.outerClassId
        ?.takeIf { it in types.composites }
    val receiver = composite ?: written
    val plainInput = values.singleOrNull()?.second ?: this.receiver
    val generic = typeParameters.isNotEmpty()

    // The synthesized input of a generic function is generic too, a transfer model, the only
    // generic model a function takes.
    val input = inputModel?.let { ServiceType.Model(it.model, transfer = generic) }
        ?: plainInput?.let(types::of)
        ?: None

    val output = when {
        flow -> None
        outputModel != null -> ServiceType.Model(outputModel.model, transfer = false)
        else -> types.of(output)
    }

    // The setter of a property without receiver takes the value like a regular function.
    val kind: FunctionKind = when {
        setter && receiver == null -> Regular
        property -> Property
        composite != null -> Factory(composite)
        receiver != null -> Extension
        else -> Regular
    }

    val models = SignatureModels(inputModel, outputModel)
        .takeIf { inputModel != null || outputModel != null }

    return ServiceFunction(
        receiver = receiver,
        name = name,
        input = input,
        output = output,
        suspend = suspend || flow,
        kind = kind,
        operator = operator,
        flow = flow,
        objectReceiver = objectReceiver,
        signature = this,
        models = models
    )
}

// The type parameters of the function the types hold, in declaration order.
private fun SignatureFunction.heldTypeParameters(types: List<SignatureType>): List<Name> {
    fun SignatureType.held(): List<Name> =
        listOfNotNull(parameter) + arguments.flatMap { it.held() }

    val held = types.flatMap { it.held() }.toSet()
    return typeParameters.map { it.name }.filter { it in held }
}

// An inline function of the service body. Its lambdas must come last, like Kotlin's trailing
// lambdas. A defaulted lambda is a nullable one, null when the program leaves it out.
private fun SignatureFunction.serviceInline(types: ServiceTypes): ServiceInline {
    // The trailing lambdas by their function type, a vararg of them by the type of its elements.
    val lambdaParameters = buildList {
        for ((name, type) in parameters.asReversed()) {
            val lambda = if (name == vararg) type.varargElement else type

            if (!lambda.isFunction) {
                break
            }

            add(0, name to lambda)
        }
    }

    val valueParameters = parameters.dropLast(lambdaParameters.size)
    val inputs = listOfNotNull(receiver?.let { ServiceNames.receiver to it }) + valueParameters

    val values = inputs.mapAll { (name, type) ->
        val element = if (name == vararg) {
            type.varargElement.inlineType(types) ?: return@mapAll null
        } else {
            null
        }

        type.takeIf { !it.isFunction }?.inlineType(types)?.let { inline ->
            InlineValue(name, inline, defaulted = name in defaulted, vararg = element)
        }
    }

    val lambdas = lambdaParameters.map { (name, type) ->
        ServiceLambda(
            name = name,
            values = type.arguments.dropLast(1).mapAll { it.inlineType(types) },
            output = type.arguments.last().inlineType(types),
            crossinline = name in crossinline || name == vararg,
            nullable = type.nullable,
            vararg = name == vararg
        )
    }

    // A Number bound is the reference of a number of that type, like NumberReference<N>.
    val inlineTypeParameters = typeParameters.mapAll { parameter ->
        val bounds = parameter.bounds.mapAll { bound ->
            if (bound.classId == StandardClassIds.Number) {
                val self = InlineType.Parameter(parameter.name, false)
                val argument = InlineArgument.Typed(self, INVARIANT)

                InlineType.Container(Shuttle.Reference.number, listOf(argument), nullable = false)
            } else {
                bound.inlineType(types)
            }
        }

        bounds?.let { InlineTypeParameter(parameter.name, it) }
    }

    return ServiceInline(
        name = name,
        typeParameters = inlineTypeParameters,
        values = values,
        output = output.inlineType(types),
        lambdas = lambdas,
        extension = receiver != null,
        member = member ?: name,
        ignorable = ignorable,
        infix = infix,
        key = key,
        source = source
    )
}

// The reference programs hold for a type, null when it has none. Only a builtin, a type parameter
// or a container may be nullable.
private fun SignatureType.inlineType(types: ServiceTypes): InlineType? {
    parameter?.let { return InlineType.Parameter(it, nullable) }

    if (classId == StandardClassIds.Unit) {
        return InlineType.Unit.takeIf { !nullable }
    }

    // Whatever it is compared with, like Comparable<R>, programs order the value by its type.
    if (classId == StandardClassIds.Comparable) {
        return InlineType.Comparable(nullable)
    }

    // A variance the reference already declares is left out, it would be redundant.
    InlineContainers[classId]?.let { reference ->
        val symbol = types.session.symbolProvider.getClassLikeSymbolByClassId(reference)
        val declared = (symbol as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()

        val inlineArguments = arguments.withIndex().toList().mapAll { (index, argument) ->
            val redundant = declared.getOrNull(index)?.variance == argument.variance
            val variance = if (redundant) INVARIANT else argument.variance

            when {
                argument.star -> InlineArgument.Star
                else -> argument.inlineType(types)?.let { InlineArgument.Typed(it, variance) }
            }
        }

        return inlineArguments?.let { InlineType.Container(reference, it, nullable) }
    }

    // A primitive array is an array of references, like Array<Int>.
    KotlinPrimitiveArrays[classId]?.let { element ->
        val builtin = SignatureType(element, nullable = false, emptyList()).inlineType(types)
        val argument = InlineArgument.Typed(builtin ?: return null, INVARIANT)

        return InlineType.Container(Shuttle.Reference.array, listOf(argument), nullable)
    }

    if (arguments.isNotEmpty() || isFunction) {
        return null
    }

    return when (val type = types.of(classId)) {
        is Builtin -> InlineType.Value(type, nullable)

        is ServiceType.Composite, is ServiceType.Resource, is ServiceType.Handle -> {
            InlineType.Value(type, nullable = false).takeIf { !nullable }
        }

        None, is ServiceType.Model, is ServiceType.Generic -> null
    }
}

private val SignatureType.isFunction: Boolean
    get() = classId.packageFqName == StandardClassIds.BASE_KOTLIN_PACKAGE &&
            classId.shortClassName.asString().startsWith("Function")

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
        is FirResolvedQualifier -> argument.namedClassId?.shortClassName
        is FirQualifiedAccessExpression -> (argument.calleeReference as? FirNamedReference)?.name
        else -> classLiteral()?.shortClassName
    }
}

// The annotation as written. Shuttle's annotations resolve with the compiler required ones, so
// reading them never resolves a declaration further than an early phase allows.
internal fun FirClassLikeSymbol<*>.annotation(
    classId: ClassId,
    session: FirSession
): FirAnnotation? = resolvedCompilerAnnotationsWithClassIds.firstOrNull { annotation ->
    annotation.classIdOn(this, session) == classId
}

// The class of an annotation. The IDE may leave an annotation unresolved at this phase.
// Its written name is then resolved through the imports of the declaring file.
private fun FirAnnotation.classIdOn(
    declaration: FirClassLikeSymbol<*>,
    session: FirSession
): ClassId? {
    toAnnotationClassIdSafe(session)?.let { return it }

    val names = (annotationTypeRef as? FirUserTypeRef)?.qualifier?.map { it.name }
        ?: return null

    val file = declaration.declaringFile() ?: return null
    return names.resolveIn(file, file.moduleData.session)
}

// The Composite entries of a service.
private fun FirExpression.compositeTypes(): List<FirExpression> =
    elements(ServiceAnnotation.composites, position = 3)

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

internal fun FirExpression.elements(name: Name, position: Int): List<FirExpression> =
    (rawArgument(name, position) as? FirCollectionLiteral)?.argumentList?.arguments.orEmpty()

private fun FirExpression.string(name: Name, position: Int): String? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? String

private fun FirExpression.boolean(name: Name, position: Int): Boolean? =
    (rawArgument(name, position) as? FirLiteralExpression)?.value as? Boolean

// A class literal argument, resolved in the scope of the file declaring the annotation.
internal fun FirExpression.classLiteral(
    name: Name,
    position: Int,
    file: FirFile?
): ClassId? = rawArgument(name, position)?.classIdIn(file)

@OptIn(UnresolvedExpressionTypeAccess::class)
private fun FirExpression.classLiteral(): ClassId? {
    val call = this as? FirGetClassCall ?: return null

    (call.argument as? FirResolvedQualifier)?.namedClassId?.let { return it }

    val kClass = call.coneTypeOrNull as? ConeClassLikeType ?: return null
    return (kClass.typeArguments.singleOrNull()?.type as? ConeClassLikeType)?.classId
}

internal fun ClassId.type(vararg arguments: ConeClassLikeType): ConeClassLikeType =
    constructClassLikeType(arrayOf(*arguments))

// The Kotlin type of a function input or output. The client holds a resource by its handle.
internal fun ServiceType.value(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is ServiceType.Generic -> error("A generic function has no invocable of its own")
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
// implements or lists in an environment, of the services they depend on, and of the stdlib service.
// Twins have no service of their own, so this is how they tell a composite field.
internal fun FirSession.visibleComposites(): Map<ClassId, ClassId> =
    serviceCache.composites.getValue()

internal fun FirSession.readVisibleComposites(): Map<ClassId, ClassId> {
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
        add(Shuttle.Stdlib.service)
    }.distinct()

    return services.fold(emptyMap()) { all, service ->
        val symbol = symbolProvider.getClassLikeSymbolByClassId(service)
        all + symbol?.serviceDescription(this)?.composites.orEmpty()
    }
}

// The mapper of a composite the module sees, the one of its closest declared supertype, or the
// automatic mapper of an enum or of a sealed hierarchy of objects no composite maps.
internal fun FirSession.compositeMapper(classId: ClassId): ClassId? {
    val composites = visibleComposites()

    return composites[classId] ?: ancestorMapper(classId, composites) ?: automaticMapper(classId)
}

// The mapper of the closest supertype mapped by a composite, so a subtype crosses like it, as
// Kotlin passes a subtype where its supertype is expected. Two composites at the same distance
// leave it unmapped. A builtin is never mapped through a supertype.
internal fun FirSession.ancestorMapper(
    classId: ClassId,
    composites: Map<ClassId, ClassId>
): ClassId? {
    if (classId in KotlinBuiltins) {
        return null
    }

    val visited = mutableSetOf(classId)
    var level = directSupertypes(classId)

    while (level.isNotEmpty()) {
        val mappers = level.mapNotNull { composites[it] }.distinct()

        if (mappers.isNotEmpty()) {
            return mappers.singleOrNull()
        }

        level = level.filter(visited::add).flatMap(::directSupertypes)
    }

    return null
}

private fun FirSession.directSupertypes(classId: ClassId): List<ClassId> {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirClassSymbol<*>
    return symbol?.resolvedSuperTypes.orEmpty().mapNotNull { it.classId }
}

// EnumMapper for an enum, SealedObjectMapper for a sealed hierarchy of objects. Shuttle builds
// both from the type, so they are generic.
internal fun FirSession.automaticMapper(classId: ClassId): ClassId? = when {
    isEnum(classId) -> Shuttle.Adapter.EnumMapper.classId
    sealedObjects(classId) != null -> Shuttle.Adapter.SealedObjectMapper.classId
    else -> null
}

// The type an automatic mapper maps: the enum itself, or the root of a sealed hierarchy of
// objects.
internal fun FirSession.automaticMapped(classId: ClassId, mapper: ClassId): ClassId =
    if (mapper == Shuttle.Adapter.SealedObjectMapper.classId) sealedObjectRoot(classId) else classId

internal val ClassId.isAutomaticMapper: Boolean
    get() = this == Shuttle.Adapter.EnumMapper.classId ||
            this == Shuttle.Adapter.SealedObjectMapper.classId

// Read from its raw kind, which needs no resolution.
internal fun FirSession.isEnum(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId)
    return (symbol as? FirRegularClassSymbol)?.classKind == ClassKind.ENUM_CLASS
}

// An enum whose values never exist, since it declares no entry.
@OptIn(DirectDeclarationsAccess::class)
internal fun FirSession.isEnumWithoutEntries(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
    return isEnum(classId) && symbol?.declarationSymbols?.none { it is FirEnumEntrySymbol } == true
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

// Whether a value of the type holds a handle, anywhere in its models, sealed cases, collections
// and maps. Only programs pass it, since it never leaves the server.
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

    return heldFields(session).any { parameter ->
        parameter.resolvedReturnType.fullyExpandedType(session).holdsHandle(session, visited + this)
    }
}

internal fun ConeKotlinType.holdsHandle(session: FirSession): Boolean =
    holdsHandle(session, emptySet())

private fun ConeKotlinType.holdsHandle(session: FirSession, visited: Set<ClassId>): Boolean {
    val classId = classId ?: return false
    val arguments = typeArguments.mapNotNull { it.type }

    return classId.holdsHandle(session, visited) ||
            arguments.any { it.fullyExpandedType(session).holdsHandle(session, visited) }
}
