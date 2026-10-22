package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.origin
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

internal object ClientServiceNames {

    val provider = Name.identifier("Provider")
    val impl = Name.identifier("Impl")
    val get = Name.identifier("get")
    val key = Name.identifier("key")
    val registrars = Name.identifier("registrars")
    val input = Name.identifier("input")
    val model = Name.identifier("model")
    val cause = Name.identifier("cause")
    val providerContext = Name.identifier("provider")
    val scopeContext = Name.identifier("scope")

    // The program-side name of a function or fault, like `Self` for `self`.
    fun program(name: Name): Name = Name.identifier(name.asString().replaceFirstChar(Char::uppercaseChar))

    // The generated interface declaring the fault reconstructions of a client service.
    fun faults(clientService: ClassId): ClassId =
        ClassId(clientService.packageFqName, Name.identifier("${clientService.shortClassName}Faults"))

    // The Impl property of a function or fault, by its position in the service.
    fun property(name: Name, index: Int): Name = Name.identifier("$name$$index")
}

internal class ClientServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(Shuttle.Annotation.ClientService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nested declarations
    ///////////////////////////////////////////////////////////////////////////

    // Reads the declared companion directly. Resolving it would re-enter the companion generation phase.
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
            ClientServiceNames.provider -> createNestedClass(owner, name, Key, ClassKind.INTERFACE) {
                modality = Modality.ABSTRACT
            }

            ClientServiceNames.impl -> createNestedClass(owner, name, Key) {
                visibility = Visibilities.Internal
                superType(service)
            }

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                superType(Shuttle.Client.Service.ClientServiceFactory.classId.constructClassLikeType(arrayOf(service)))
            }

            else -> return null
        }

        return classLike.symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        val service = classSymbol.clientService ?: return emptySet()

        return when {
            classSymbol.isCompanion -> setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, Shuttle.Client.Service.ClientServiceFactory.create)

            !classSymbol.isGenerated -> emptySet()
            classSymbol.name == ClientServiceNames.provider -> setOf(ClientServiceNames.get)
            classSymbol.name == ClientServiceNames.impl -> setOf(INIT) + service.implementationNames()
            else -> emptySet()
        }
    }

    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated && it.clientService != null } ?: return emptyList()

        val constructor = when {
            owner.isCompanion -> createDefaultPrivateConstructor(owner, Key)
            owner.name == ClientServiceNames.impl -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                valueParameter(ClientServiceNames.registrars, Shuttle.Client.Service.ClientServiceRegistrars.classId.type())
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

        val function = when {
            owner.isCompanion && callableId.callableName == Shuttle.Client.Service.ClientServiceFactory.create ->
                createMemberFunction(owner, Key, callableId.callableName, serviceType) {
                    status { isOverride = true }
                    valueParameter(ClientServiceNames.registrars, Shuttle.Client.Service.ClientServiceRegistrars.classId.type())
                }

            !owner.isGenerated -> return emptyList()

            owner.name == ClientServiceNames.provider -> createMemberFunction(owner, Key, ClientServiceNames.get, serviceType) {
                modality = Modality.ABSTRACT
                status { isOperator = true }
                valueParameter(ClientServiceNames.key, service.companion.type())
            }

            else -> return emptyList()
        }

        return listOf(function.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // internal val name$index: Invocable<Input, Import, Export, Output>
    // internal val fault$index: Catchable<Model, Model.Export>
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner?.takeIf { it.isGenerated && it.name == ClientServiceNames.impl } ?: return emptyList()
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
            Shuttle.Client.Fault.catchable.type(model.model.type(), model.export.type())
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

        return names.functions.mapIndexed { index, name -> ClientServiceNames.property(name, index) } +
                names.faults.mapIndexed { index, name -> ClientServiceNames.property(name, index) }
    }

    private val FirClassSymbol<*>.isClientService: Boolean
        get() = session.predicateBasedProvider.matches(Shuttle.Annotation.ClientService.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = (origin as? FirDeclarationOrigin.Plugin)?.key == Key

    private val FirClassSymbol<*>.isCompanion: Boolean
        get() = this is FirRegularClassSymbol && rawStatus.isCompanion

    // The client service owning this generated declaration or companion.
    private val FirClassSymbol<*>.clientService: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer) as? FirRegularClassSymbol
            return symbol?.takeIf { it.isClientService }
        }

    private val FirClassSymbol<*>.companion: ClassId
        get() = classId.createNestedClassId(DEFAULT_NAME_FOR_COMPANION_OBJECT)

    companion object Key : GeneratedDeclarationKey()
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

private fun ServiceType.value(): ConeClassLikeType = when (this) {
    ServiceType.None -> StandardClassIds.Unit.type()
    is ServiceType.Builtin -> value.type()
    is ServiceType.Model -> model.type()
}

private fun ServiceType.import(): ConeClassLikeType = when (this) {
    ServiceType.None -> StandardClassIds.Unit.type()
    is ServiceType.Builtin -> primitive.type()
    is ServiceType.Model -> import.type()
}

private fun ServiceType.export(): ConeClassLikeType = when (this) {
    ServiceType.None -> StandardClassIds.Unit.type()
    is ServiceType.Builtin -> primitive.type()
    is ServiceType.Model -> export.type()
}
