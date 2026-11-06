package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ServerService
import shuttle.plugins.compiler.Shuttle.Server.Service.ServerServiceFactory
import shuttle.plugins.compiler.Shuttle.Server.Service.ServerServiceRegistrars
import shuttle.plugins.compiler.fir.isCompanion
import shuttle.plugins.compiler.fir.isGeneratedBy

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

    // Reads the declared companion directly.
    // Resolving it would re-enter the companion generation phase.
    @OptIn(SymbolInternals::class)
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isServerService &&
                classSymbol.companionObjectSymbol == null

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
            return (names.functions + names.faults).toSet()
        }

        if (!classSymbol.isCompanion || classSymbol.serverService == null) {
            return emptySet()
        }

        return setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ServerServiceFactory.install)
    }

    // The interface functions and matchers of this name, or the companion install.
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        owner.functionsOf?.let { serverService ->
            val service = serverService.implementedService(session) ?: return emptyList()
            val bindings = serverService.resourceBindings(session)
            val name = callableId.callableName

            val functions = service.functions.filter { it.name == name }.map { serviceFunction ->
                function(owner, serviceFunction, bindings) ?: return emptyList()
            }

            val matchers = service.faults.filter { !it.abstract && it.name == name }.map { fault ->
                matcher(owner, fault)
            }

            return functions + matchers
        }

        return listOfNotNull(install(owner, callableId))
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

    // fun name(field: Type, ...): Output, abstract
    // A builtin input is a single parameter, a model input gives its constructor parameters.
    // The server receives and returns the concrete resources, the client holds their handles.
    // A marker without binding stays itself, the checker reports it.
    private fun function(
        owner: FirClassSymbol<*>,
        function: ServiceFunction,
        bindings: Map<ClassId, ClassId>
    ): FirNamedFunctionSymbol? {
        val parameters = parameters(function.input, bindings) ?: return null

        val output = when (val output = function.output) {
            is Resource -> bindings.bound(output.type)
            else -> output.value()
        }

        return createMemberFunction(owner, Key, function.name, output) {
            modality = ABSTRACT
            status { isSuspend = function.suspend }

            parameters.forEach { (name, type) ->
                valueParameter(name, type)
            }
        }.symbol
    }

    // fun fault(throwable: Throwable): Model? = null
    // Optional, it matches nothing until the server service overrides it.
    private fun matcher(owner: FirClassSymbol<*>, fault: ServiceFault): FirNamedFunctionSymbol {
        val returnType = fault.model.constructClassLikeType(emptyArray(), isMarkedNullable = true)

        return createMemberFunction(owner, Key, fault.name, returnType) {
            modality = OPEN
            valueParameter(ServerServiceNames.throwable, StandardClassIds.Throwable.type())
        }.symbol
    }

    // Null when an input model cannot be read.
    private fun parameters(
        input: ServiceType,
        bindings: Map<ClassId, ClassId>
    ): List<Pair<Name, ConeKotlinType>>? = when (input) {
        None -> emptyList()
        is Builtin -> listOf(ServerServiceNames.value to input.value.type())
        is Resource -> listOf(ServerServiceNames.value to bindings.bound(input.type))
        is Composite -> listOf(ServerServiceNames.value to input.type.type())
        is Model -> {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(input.model)
            val constructor = (symbol as? FirClassSymbol<*>)?.primaryConstructorIfAny(session)

            constructor?.valueParameterSymbols?.map { parameter ->
                parameter.name to parameter.resolvedReturnType.resource(bindings)
            }
        }
    }

    // The concrete resource a handle field stands for, or the type itself.
    private fun ConeKotlinType.resource(bindings: Map<ClassId, ClassId>): ConeKotlinType {
        val type = this as? ConeClassLikeType ?: return this

        if (type.classId != Shuttle.Resource.handle) {
            return this
        }

        val marker = type.typeArguments.single().type?.classId ?: return this
        return bindings.bound(marker)
    }

    private fun Map<ClassId, ClassId>.bound(marker: ClassId): ConeKotlinType =
        (this[marker] ?: marker).type()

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
