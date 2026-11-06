package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ClientService
import shuttle.plugins.compiler.Shuttle.Client.Service.ClientServiceFactory
import shuttle.plugins.compiler.Shuttle.Client.Service.ClientServiceRegistrars
import shuttle.plugins.compiler.fir.isCompanion
import shuttle.plugins.compiler.fir.isGeneratedBy

internal class ClientServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Faults interface
    ///////////////////////////////////////////////////////////////////////////

    // Declared even without concrete faults, which cannot be read this early.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun getTopLevelClassIds(): Set<ClassId> =
        clientServices().mapTo(mutableSetOf()) { ClientServiceNames.faults(it.classId) }

    // Internal like an internal client service, public otherwise.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        val clientService = clientServices().firstOrNull { it.faults == classId }
            ?: return null

        val internal = clientService.rawStatus.visibility == Visibilities.Internal

        return createTopLevelClass(classId, Key, INTERFACE) {
            modality = ABSTRACT
            visibility = if (internal) Visibilities.Internal else Visibilities.Public
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nested declarations
    ///////////////////////////////////////////////////////////////////////////

    // Reads the declared companion directly.
    // Resolving it would re-enter the companion generation phase.
    @OptIn(SymbolInternals::class)
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol || !classSymbol.isClientService) {
            return emptySet()
        }

        val names = mutableSetOf(ClientServiceNames.provider, ClientServiceNames.impl)

        if (classSymbol.companionObjectSymbol == null) {
            names += DEFAULT_NAME_FOR_COMPANION_OBJECT
        }

        return names
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isClientService) {
            return null
        }

        val service = owner.classId.constructClassLikeType()

        val classLike = when (name) {
            ClientServiceNames.provider -> {
                createNestedClass(owner, name, Key, INTERFACE) {
                    modality = ABSTRACT
                }
            }

            ClientServiceNames.impl -> createNestedClass(owner, name, Key) {
                visibility = Visibilities.Internal
                superType(service)
            }

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                superType(ClientServiceFactory.classId.constructClassLikeType(arrayOf(service)))
            }

            else -> return null
        }

        return classLike.symbol
    }

    // The faults interface takes names only, so a service from source needs no resolved arguments.
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        classSymbol.faultsOf?.let { clientService ->
            return clientService.implementedServiceNames(session)?.faults.orEmpty().toSet()
        }

        val service = classSymbol.clientService ?: return emptySet()

        return when {
            classSymbol.isCompanion -> {
                setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ClientServiceFactory.create)
            }

            !classSymbol.isGenerated -> emptySet()
            classSymbol.name == ClientServiceNames.provider -> setOf(ClientServiceNames.get)
            classSymbol.name == ClientServiceNames.impl -> {
                setOf(INIT) + service.implementationNames()
            }
            else -> emptySet()
        }
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated && it.clientService != null }
            ?: return emptyList()

        val constructor = when {
            owner.isCompanion -> createDefaultPrivateConstructor(owner, Key)
            owner.name == ClientServiceNames.impl -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                valueParameter(
                    ClientServiceNames.registrars,
                    ClientServiceRegistrars.classId.type()
                )
            }

            else -> return emptyList()
        }

        return listOf(constructor.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        owner.faultsOf?.let { clientService ->
            val service = clientService.implementedService(session) ?: return emptyList()

            return service.faults
                .filter { !it.abstract && it.name == callableId.callableName }
                .map { reconstruction(owner, it) }
        }

        val service = owner.clientService ?: return emptyList()
        val serviceType = service.classId.constructClassLikeType()

        val isCreate = callableId.callableName == ClientServiceFactory.create

        val function = when {
            owner.isCompanion && isCreate -> {
                createMemberFunction(owner, Key, callableId.callableName, serviceType) {
                    status { isOverride = true }
                    valueParameter(
                        ClientServiceNames.registrars,
                        ClientServiceRegistrars.classId.type()
                    )
                }
            }

            !owner.isGenerated -> return emptyList()

            owner.name == ClientServiceNames.provider -> {
                createMemberFunction(owner, Key, ClientServiceNames.get, serviceType) {
                    modality = ABSTRACT
                    status { isOperator = true }
                    valueParameter(ClientServiceNames.key, service.companion.type())
                }
            }

            else -> return emptyList()
        }

        return listOf(function.symbol)
    }

    // fun fault(model: Model, cause: Throwable?): Throwable, abstract
    // An abstract fault is never received, so it is never rebuilt.
    private fun reconstruction(
        owner: FirClassSymbol<*>,
        fault: ServiceFault
    ): FirNamedFunctionSymbol {
        val throwable = StandardClassIds.Throwable.type()

        val cause = StandardClassIds.Throwable.constructClassLikeType(
            emptyArray(),
            isMarkedNullable = true
        )

        return createMemberFunction(owner, Key, fault.name, throwable) {
            modality = ABSTRACT
            valueParameter(ClientServiceNames.model, fault.model.type())
            valueParameter(ClientServiceNames.cause, cause)
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // internal val name$index: Invocable<Input, Import, Export, Output>
    // internal val fault$index: ConcreteCatchable<Model, Model.Export>, or Catchable when abstract
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner?.takeIf { it.isGenerated && it.name == ClientServiceNames.impl }
            ?: return emptyList()

        val service = owner.clientService?.implementedService(session) ?: return emptyList()

        val functions = service.functions.filterIndexed { index, function ->
            ClientServiceNames.property(function.name, index) == callableId.callableName
        }.map { function ->
            Shuttle.Client.Invocable.classId.type(
                function.input.value(),
                function.input.import(),
                function.output.export(),
                function.output.value()
            )
        }

        val faults = service.faults.filterIndexed { index, fault ->
            ClientServiceNames.property(fault.name, index) == callableId.callableName
        }.map { fault ->
            val model = ServiceType.model(fault.model, session)
            fault.catchable().type(model.model.type(), model.export.type())
        }

        return (functions + faults).map { type ->
            createMemberProperty(owner, Key, callableId.callableName, type) {
                visibility = Visibilities.Internal
            }.symbol
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // Names only, so a service from source does not need its annotation arguments resolved.
    private fun FirRegularClassSymbol.implementationNames(): List<Name> {
        val names = implementedServiceNames(session) ?: return emptyList()

        fun List<Name>.properties() = mapIndexed { index, name ->
            ClientServiceNames.property(name, index)
        }

        return names.functions.properties() + names.faults.properties()
    }

    private fun clientServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ClientService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

    private val FirRegularClassSymbol.faults: ClassId
        get() = ClientServiceNames.faults(classId)

    // The client service of this generated faults interface.
    private val FirClassSymbol<*>.faultsOf: FirRegularClassSymbol?
        get() {
            if (!isGenerated || classId.isNestedClass) {
                return null
            }

            return clientServices().firstOrNull { it.faults == classId }
        }

    private val FirClassSymbol<*>.isClientService: Boolean
        get() = session.predicateBasedProvider.matches(ClientService.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The client service owning this generated declaration or companion.
    private val FirClassSymbol<*>.clientService: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer)
            return (symbol as? FirRegularClassSymbol)?.takeIf { it.isClientService }
        }

    private val FirClassSymbol<*>.companion: ClassId
        get() = classId.createNestedClassId(DEFAULT_NAME_FOR_COMPANION_OBJECT)

    companion object Key : GeneratedDeclarationKey()
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

private fun ServiceType.import(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is Builtin -> primitive.type()
    is Model -> import.type()
    is Resource -> Shuttle.Primitive.resource.type(type.type())
    is Composite -> Shuttle.Primitive.composite.type(type.type(), mapper.type())
}

private fun ServiceType.export(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is Builtin -> primitive.type()
    is Model -> export.type()
    is Resource -> Shuttle.Primitive.resource.type(type.type())
    is Composite -> Shuttle.Primitive.composite.type(type.type(), mapper.type())
}
