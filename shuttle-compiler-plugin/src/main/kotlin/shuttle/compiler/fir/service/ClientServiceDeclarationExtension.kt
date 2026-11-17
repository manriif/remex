package shuttle.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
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
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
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
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Annotation.ClientService
import shuttle.compiler.Shuttle.Client.Service.ClientServiceFactory
import shuttle.compiler.Shuttle.Client.Service.ClientServiceRegistrars
import shuttle.compiler.fir.getsCompanion
import shuttle.compiler.fir.isCompanion
import shuttle.compiler.fir.isGeneratedBy

internal class ClientServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nested declarations
    ///////////////////////////////////////////////////////////////////////////

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol || !classSymbol.isClientService) {
            return emptySet()
        }

        val names = mutableSetOf(ClientServiceNames.provider, ClientServiceNames.stub)

        if (classSymbol.getsCompanion(Key)) {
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
        val stub = owner.classId.createNestedClassId(ClientServiceNames.stub)
            .constructClassLikeType()

        val classLike = when (name) {
            ClientServiceNames.provider -> {
                createNestedClass(owner, name, Key, INTERFACE) {
                    modality = ABSTRACT
                }
            }

            ClientServiceNames.stub -> createNestedClass(owner, name, Key)

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                val factory = ClientServiceFactory.classId
                superType(factory.constructClassLikeType(arrayOf(service, stub)))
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
        val service = classSymbol.clientService ?: return emptySet()

        return when {
            classSymbol.isCompanion -> {
                setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ClientServiceFactory.create)
            }

            !classSymbol.isGenerated -> emptySet()
            classSymbol.name == ClientServiceNames.provider -> setOf(ClientServiceNames.get)

            classSymbol.name == ClientServiceNames.stub -> {
                setOf(INIT, ClientServiceNames.service) + service.implementationNames()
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

            owner.name == ClientServiceNames.stub -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                visibility = Visibilities.Internal
                valueParameter(ClientServiceNames.service, owner.clientService!!.classId.type())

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

        val service = owner.clientService ?: return emptyList()
        val serviceType = service.classId.constructClassLikeType()
        val stubType = service.classId.createNestedClassId(ClientServiceNames.stub).type()

        val isCreate = callableId.callableName == ClientServiceFactory.create

        val function = when {
            // override fun create(service: Service, registrars: ClientServiceRegistrars): Stub
            owner.isCompanion && isCreate -> {
                createMemberFunction(owner, Key, callableId.callableName, stubType) {
                    status { isOverride = true }
                    valueParameter(ClientServiceNames.service, serviceType)

                    valueParameter(
                        ClientServiceNames.registrars,
                        ClientServiceRegistrars.classId.type()
                    )
                }
            }

            !owner.isGenerated -> return emptyList()

            owner.name == ClientServiceNames.provider -> {
                createMemberFunction(owner, Key, ClientServiceNames.get, stubType) {
                    modality = ABSTRACT
                    status { isOperator = true }
                    valueParameter(ClientServiceNames.key, service.companion.type())
                }
            }

            else -> return emptyList()
        }

        return listOf(function.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // val service: Service, the instance the stub calls for faults and inline functions
    // internal val name$key: Invocable<Input, Import, Export, Output>, or GenericFunction for a
    // function with type parameters, whose invocable each call makes
    // internal val fault$index: ConcreteCatchable<Model, Model.Export>, or Catchable when abstract
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner?.takeIf { it.isGenerated && it.name == ClientServiceNames.stub }
            ?: return emptyList()

        val clientService = owner.clientService ?: return emptyList()

        if (callableId.callableName == ClientServiceNames.service) {
            val type = clientService.classId.type()
            return listOf(createMemberProperty(owner, Key, ClientServiceNames.service, type).symbol)
        }

        val service = clientService.implementedService(session) ?: return emptyList()

        val functions = service.functions.filter { function ->
            ClientServiceNames.property(function.name, function.key) == callableId.callableName
        }.map { function ->
            if (function.signature.typeParameters.isNotEmpty()) {
                return@map Shuttle.Client.GenericFunction.classId.type()
            }

            Shuttle.Client.Invocable.classId.type(
                function.input.value(),
                function.input.import(),
                function.output.export(),
                function.models?.output?.value ?: function.output.value()
            )
        }

        val faults = service.faults.filterIndexed { index, fault ->
            ClientServiceNames.property(fault.name, index.toString()) == callableId.callableName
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

        val functions = names.functions.map { (name, key) ->
            ClientServiceNames.property(name, key)
        }

        val faults = names.faults.mapIndexed { index, name ->
            ClientServiceNames.property(name, index.toString())
        }

        return functions + faults
    }

    private fun clientServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ClientService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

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

// A generic function has no invocable of its own, so no type of a type parameter.
private fun ServiceType.import(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is ServiceType.Generic -> error("A generic function has no invocable of its own")
    is Builtin -> reference.type()
    is Model -> import.type()
    is Resource -> Shuttle.Reference.resource.type(type.type())
    is Handle -> Shuttle.Reference.handle.type(type.type())
    is Composite -> Shuttle.Reference.composite.type(type.type(), mapperType())
}

// The mapper of an enum or of a sealed hierarchy of objects is generic, like EnumMapper<Status>.
private fun ServiceType.Composite.mapperType(): ConeClassLikeType =
    if (mapper.isAutomaticMapper) mapper.type(mapped.type()) else mapper.type()

private fun ServiceType.export(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is ServiceType.Generic -> error("A generic function has no invocable of its own")
    is Builtin -> reference.type()
    is Model -> export.type()
    is Resource -> Shuttle.Reference.resource.type(type.type())
    is Handle -> Shuttle.Reference.handle.type(type.type())
    is Composite -> Shuttle.Reference.composite.type(type.type(), mapperType())
}
