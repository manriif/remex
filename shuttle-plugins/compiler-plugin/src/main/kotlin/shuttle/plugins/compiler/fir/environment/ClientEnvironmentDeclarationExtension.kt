package shuttle.plugins.compiler.fir.environment

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ClientEnvironment
import shuttle.plugins.compiler.Shuttle.Client.ClientEnvironmentFactory
import shuttle.plugins.compiler.Shuttle.Client.Service.ClientServiceRegistrar
import shuttle.plugins.compiler.fir.service.ClientServiceNames

// Declares the Impl of an environment, with one get per client service, and its factory companion.
internal class ClientEnvironmentDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientEnvironment.predicate)
    }

    // Reads the declared companion directly.
    // Resolving it would re-enter the companion generation phase.
    @OptIn(SymbolInternals::class)
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol || !classSymbol.isEnvironment) {
            return emptySet()
        }

        val names = mutableSetOf(ClientEnvironmentNames.impl)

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
        if (owner !is FirRegularClassSymbol || !owner.isEnvironment) {
            return null
        }

        val environment = owner.classId.constructClassLikeType()

        val classLike = when (name) {
            ClientEnvironmentNames.impl -> createNestedClass(owner, name, Key) {
                visibility = Visibilities.Internal
                superType(environment)
            }

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                val factory = ClientEnvironmentFactory.classId
                superType(factory.constructClassLikeType(arrayOf(environment)))
            }

            else -> return null
        }

        return classLike.symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (classSymbol.environment == null) {
            return emptySet()
        }

        val isImpl = classSymbol.isGenerated && classSymbol.name == ClientEnvironmentNames.impl

        return when {
            classSymbol.isCompanion -> {
                val constructor = INIT.takeIf { classSymbol.isGenerated }
                setOfNotNull(constructor, ClientEnvironmentFactory.create)
            }

            isImpl -> setOf(INIT, ClientServiceNames.get)
            else -> emptySet()
        }
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated } ?: return emptyList()
        val environment = owner.environment ?: return emptyList()

        val constructor = when {
            owner.isCompanion -> createDefaultPrivateConstructor(owner, Key)
            owner.name == ClientEnvironmentNames.impl -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                environment.clientServices().forEachIndexed { index, clientService ->
                    val type = clientService.constructClassLikeType()
                    valueParameter(ClientEnvironmentNames.service(index), type)
                }
            }

            else -> return emptyList()
        }

        return listOf(constructor.symbol)
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val environment = owner.environment ?: return emptyList()
        val environmentType = environment.classId.constructClassLikeType()

        val isCreate = callableId.callableName == ClientEnvironmentFactory.create

        // override fun ClientServiceRegistrar.create(): Environment
        if (owner.isCompanion && isCreate) {
            val name = callableId.callableName

            val create = createMemberFunction(owner, Key, name, environmentType) {
                status { isOverride = true }
                extensionReceiverType(ClientServiceRegistrar.classId.constructClassLikeType())
            }

            return listOf(create.symbol)
        }

        // override operator fun get(key: Service.Companion): Service, once per client service
        if (!owner.isGenerated || callableId.callableName != ClientServiceNames.get) {
            return emptyList()
        }

        return environment.clientServices().map { clientService ->
            val type = clientService.constructClassLikeType()
            val companion = clientService.createNestedClassId(DEFAULT_NAME_FOR_COMPANION_OBJECT)

            createMemberFunction(owner, Key, ClientServiceNames.get, type) {
                status {
                    isOverride = true
                    isOperator = true
                }

                valueParameter(ClientServiceNames.key, companion.constructClassLikeType())
            }.symbol
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // The client services of an environment, in the order of its Provider supertypes.
    private fun FirRegularClassSymbol.clientServices(): List<ClassId> =
        resolvedSuperTypes.mapNotNull { supertype ->
            val provider = (supertype as? ConeClassLikeType)?.classId ?: return@mapNotNull null
            val clientService = provider.outerClassId ?: return@mapNotNull null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(clientService)
                ?: return@mapNotNull null

            clientService.takeIf {
                provider.shortClassName == ClientServiceNames.provider &&
                        symbol.hasAnnotation(Shuttle.Annotation.ClientService.classId, session)
            }
        }

    private val FirClassSymbol<*>.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ClientEnvironment.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = (origin as? FirDeclarationOrigin.Plugin)?.key == Key

    private val FirClassSymbol<*>.isCompanion: Boolean
        get() = this is FirRegularClassSymbol && rawStatus.isCompanion

    // The environment owning this generated declaration or companion.
    private val FirClassSymbol<*>.environment: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer)
            return (symbol as? FirRegularClassSymbol)?.takeIf { it.isEnvironment }
        }

    companion object Key : GeneratedDeclarationKey()
}
