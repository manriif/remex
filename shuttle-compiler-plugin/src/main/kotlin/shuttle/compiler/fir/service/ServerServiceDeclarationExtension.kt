package shuttle.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.builder.buildLiteralExpression
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.JvmStandardClassIds
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.ConstantValueKind
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Annotation.ServerService
import shuttle.compiler.Shuttle.Server.Service.ServerServiceFactory
import shuttle.compiler.Shuttle.Server.Service.ServerServiceRegistrars
import shuttle.compiler.fir.getsCompanion
import shuttle.compiler.fir.isCompanion
import shuttle.compiler.fir.isGeneratedBy

// Declares the functions interface a server service implements, and its factory companion,
// which registers the entries of an instance.
internal class ServerServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions interface
    ///////////////////////////////////////////////////////////////////////////

    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun getTopLevelClassIds(): Set<ClassId> =
        serverServices().mapTo(mutableSetOf()) { ServerServiceNames.functions(it.classId) }

    // Internal like an internal server service, public otherwise.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        val serverService = serverServices().firstOrNull { it.functions == classId }
            ?: return null

        val internal = serverService.rawStatus.visibility == Visibilities.Internal

        return createTopLevelClass(classId, Key, INTERFACE) {
            modality = ABSTRACT
            visibility = if (internal) Visibilities.Internal else Visibilities.Public
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isServerService &&
                classSymbol.getsCompanion(Key)

        return if (needsCompanion) setOf(DEFAULT_NAME_FOR_COMPANION_OBJECT) else emptySet()
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isServerService) {
            return null
        }

        if (name != DEFAULT_NAME_FOR_COMPANION_OBJECT) {
            return null
        }

        val serverService = owner.classId.constructClassLikeType()

        return createCompanionObject(owner, Key) {
            superType(ServerServiceFactory.classId.constructClassLikeType(arrayOf(serverService)))
        }.symbol
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner

        if (!owner.isGenerated || owner.serverService == null) {
            return emptyList()
        }

        return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Members
    ///////////////////////////////////////////////////////////////////////////

    // The interface takes names only, so a service from source needs no resolved arguments.
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        classSymbol.functionsOf?.let { serverService ->
            val names = serverService.implementedServiceNames(session) ?: return emptySet()
            val resources = serverService.resourceBindings(session).isNotEmpty()
            val handles = serverService.handleBindings(session).isNotEmpty()

            val helpers = listOfNotNull(
                ServerServiceNames.asHandle.takeIf { resources || handles },
                ServerServiceNames.resource.takeIf { resources },
                ServerServiceNames.value.takeIf { handles }
            )

            return (names.functions.map { it.first } + helpers).toSet()
        }

        if (!classSymbol.isCompanion || classSymbol.serverService == null) {
            return emptySet()
        }

        return setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ServerServiceFactory.install)
    }

    // The interface functions of this name, or the companion install.
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        owner.functionsOf?.let { serverService ->
            val service = serverService.implementedService(session) ?: return emptyList()
            val resources = serverService.resourceBindings(session)
            val handles = serverService.handleBindings(session)
            val bindings = resources + handles
            val name = callableId.callableName

            if (name == ServerServiceNames.asHandle) {
                val resourceHandles = resources.map { (marker, resource) ->
                    asHandle(owner, marker, resource, Shuttle.Resource.handle)
                }

                val serverHandles = handles.map { (marker, type) ->
                    asHandle(owner, marker, type, Shuttle.Handle.serverHandle)
                }

                return resourceHandles + serverHandles
            }

            val functions = service.functions.filter {
                it.name == name && !it.signature.serverProperty
            }

            return functions.map { signature(owner, it.signature, bindings, service) }
        }

        return listOfNotNull(install(owner, callableId))
    }

    // The resource of each handle the server service may hold, read by bound marker.
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner ?: return emptyList()
        val serverService = owner.functionsOf ?: return emptyList()

        val helpers = when (callableId.callableName) {
            ServerServiceNames.resource -> serverService.resourceBindings(session).map {
                (marker, resource) -> held(owner, marker, resource, Shuttle.Resource.handle)
            }

            ServerServiceNames.value -> serverService.handleBindings(session).map {
                (marker, type) -> held(owner, marker, type, Shuttle.Handle.serverHandle)
            }

            else -> emptyList()
        }

        val service = serverService.implementedService(session) ?: return helpers
        val bindings = serverService.resourceBindings(session) +
                serverService.handleBindings(session)

        val accessors = service.functions.map { it.signature }.filter {
            it.serverProperty && it.name == callableId.callableName
        }

        val properties = accessors.filter { !it.setter }.map { getter ->
            val variable = accessors.any { it.setter }
            property(owner, getter, variable, bindings, service)
        }

        return helpers + properties
    }

    // val name: Output, abstract, from a property of the service body without a receiver, or a
    // var when the service declares it so.
    private fun property(
        owner: FirClassSymbol<*>,
        property: SignatureFunction,
        variable: Boolean,
        bindings: Map<ClassId, ClassId>,
        service: ServiceDescription
    ): FirPropertySymbol {
        fun SignatureType.bound() = server(bindings, service.resources, service.handles)

        return createMemberProperty(
            owner = owner,
            key = Key,
            name = property.name,
            returnType = property.output.bound(),
            isVal = !variable,
            hasBackingField = false
        ) {
            modality = ABSTRACT
        }.symbol
    }

    // fun Resource.asHandle(): ResourceHandle<Marker>, for an output or an emitted model.
    private fun asHandle(
        owner: FirClassSymbol<*>,
        marker: ClassId,
        resource: ClassId,
        handleType: ClassId
    ): FirNamedFunctionSymbol {
        val handle = handleType.constructClassLikeType(arrayOf(marker.type()))

        return createMemberFunction(owner, Key, ServerServiceNames.asHandle, handle) {
            modality = OPEN
            extensionReceiverType(resource.type())
        }.symbol
    }

    // val ResourceHandle<Marker>.resource: Resource, or val ServerHandle<Marker>.value: Concrete,
    // for a nested input. Each getter has its own JVM name, the handles of every marker erase to
    // the same type.
    private fun held(
        owner: FirClassSymbol<*>,
        marker: ClassId,
        resource: ClassId,
        handleType: ClassId
    ): FirPropertySymbol {
        val handle = handleType.constructClassLikeType(arrayOf(marker.type()))
        val server = handleType == Shuttle.Handle.serverHandle
        val name = if (server) ServerServiceNames.value else ServerServiceNames.resource

        val property = createMemberProperty(
            owner = owner,
            key = Key,
            name = name,
            returnType = resource.type(),
            hasBackingField = false
        ) {
            modality = OPEN
            extensionReceiverType(handle)
        }

        val prefix = if (server) "getValueOf" else "getResourceOf"
        val jvmName = jvmName("$prefix${marker.shortClassName}")
        property.getter?.replaceAnnotations(listOf(jvmName))

        return property.symbol
    }

    // @JvmName(name)
    private fun jvmName(name: String): FirAnnotation = buildAnnotation {
        annotationTypeRef = JvmStandardClassIds.Annotations.JvmName.constructClassLikeType()
            .toFirResolvedTypeRef()

        argumentMapping = buildAnnotationArgumentMapping {
            mapping[Name.identifier("name")] =
                buildLiteralExpression(null, ConstantValueKind.String, name, setType = true)
        }
    }

    // override fun install(registrars: ServerServiceRegistrars, service: ServerService)
    private fun install(owner: FirClassSymbol<*>, callableId: CallableId): FirNamedFunctionSymbol? {
        val serverService = owner.serverService ?: return null

        if (!owner.isCompanion || callableId.callableName != ServerServiceFactory.install) {
            return null
        }

        val returnType = StandardClassIds.Unit.constructClassLikeType()

        return createMemberFunction(owner, Key, callableId.callableName, returnType) {
            status { isOverride = true }
            valueParameter(ServerServiceNames.registrars, ServerServiceRegistrars.classId.type())
            valueParameter(ServerServiceNames.service, serverService.classId.type())
        }.symbol
    }

    // fun name(receiver: Receiver, parameters): Output, abstract, from a function of the service
    // body or a property with a receiver. Taking the receiver as a parameter keeps the
    // implementation from shadowing the function it mirrors, like String.trim(). A marker on top
    // is bound to its concrete type, like in annotated functions, and is held through its handle
    // below. A flow function emits into a collector it takes last, so it suspends and returns
    // nothing.
    private fun signature(
        owner: FirClassSymbol<*>,
        function: SignatureFunction,
        bindings: Map<ClassId, ClassId>,
        service: ServiceDescription
    ): FirNamedFunctionSymbol {
        fun SignatureType.bound() = server(bindings, service.resources, service.handles)

        val output = if (function.flow) StandardClassIds.Unit.type() else function.output.bound()

        return createMemberFunction(owner, Key, function.name, output) {
            modality = ABSTRACT

            status { isSuspend = function.suspend || function.flow }

            function.receiver?.let { valueParameter(ServiceNames.receiver, it.bound()) }

            function.parameters.forEach { (name, type) ->
                valueParameter(name, type.bound())
            }

            if (function.flow) {
                valueParameter(ServiceNames.collector, function.collector.bound())
            }
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun serverServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ServerService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

    private val FirRegularClassSymbol.functions: ClassId
        get() = ServerServiceNames.functions(classId)

    // The server service of this generated functions interface.
    private val FirClassSymbol<*>.functionsOf: FirRegularClassSymbol?
        get() {
            if (!isGenerated || classId.isNestedClass) {
                return null
            }

            return serverServices().firstOrNull { it.functions == classId }
        }

    private val FirClassSymbol<*>.isServerService: Boolean
        get() = session.predicateBasedProvider.matches(ServerService.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The server service owning this companion.
    private val FirClassSymbol<*>.serverService: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer)
            return (symbol as? FirRegularClassSymbol)?.takeIf { it.isServerService }
        }

    companion object Key : GeneratedDeclarationKey()
}

///////////////////////////////////////////////////////////////////////////
// Signatures
///////////////////////////////////////////////////////////////////////////

// A property with a receiver is implemented as a function taking it.
private val SignatureFunction.serverProperty: Boolean
    get() = property && receiver == null
