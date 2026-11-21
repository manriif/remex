package shuttle.compiler.fir.environment

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.impl.toConeType
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Annotation.ServerEnvironment
import shuttle.compiler.fir.getsCompanion
import shuttle.compiler.fir.isCompanion
import shuttle.compiler.fir.isGeneratedBy

// Declares operator fun invoke(serverService, ...): ServerEnvironmentFactory on the companion
// of an environment, with one parameter per listed server service: how a session gets its
// instance from its connection.
internal class ServerEnvironmentDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerEnvironment.predicate)
    }

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isEnvironment &&
                classSymbol.getsCompanion(Key)

        return if (needsCompanion) setOf(DEFAULT_NAME_FOR_COMPANION_OBJECT) else emptySet()
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isEnvironment) {
            return null
        }

        if (name != DEFAULT_NAME_FOR_COMPANION_OBJECT) {
            return null
        }

        return createCompanionObject(owner, Key).symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (!classSymbol.isCompanion || classSymbol.environment == null) {
            return emptySet()
        }

        return setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, OperatorNameConventions.INVOKE)
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner

        if (!owner.isGenerated || owner.environment == null) {
            return emptyList()
        }

        return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
    }

    @OptIn(SymbolInternals::class)
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val environment = owner.environment ?: return emptyList()

        if (!owner.isCompanion || callableId.callableName != OperatorNameConventions.INVOKE) {
            return emptyList()
        }

        // Resolving the supertypes reads the services, see ServerEnvironmentSupertypeExtension.
        val _ = environment.resolvedSuperTypes
        val serverServices = environment.fir.serverServices.orEmpty()
        val factory = Shuttle.Server.ServerEnvironmentFactory

        // operator fun <C : Connection> invoke(service: (C) -> Service = ...):
        //     ServerEnvironmentFactory<C>
        val invoke = createMemberFunction(owner, Key, callableId.callableName, { parameters ->
            factory.classId.constructClassLikeType(arrayOf(parameters.single().connection))
        }) {
            status { isOperator = true }

            typeParameter(ServerEnvironmentNames.connection) {
                bound { factory.connection.constructClassLikeType() }
            }

            serverServices.forEach { serverService ->
                val service = serverService.constructClassLikeType()

                valueParameter(
                    environmentParameter(serverService),
                    { parameters -> provider(parameters.single().connection, service) },
                    hasDefaultValue = session.isConstructible(serverService)
                )
            }
        }

        return listOf(invoke.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private val FirTypeParameterRef.connection: ConeKotlinType
        get() = symbol.toConeType()

    // How a session gets its instance of the service: (C) -> Service.
    private fun provider(connection: ConeKotlinType, service: ConeKotlinType): ConeKotlinType =
        StandardClassIds.FunctionN(1).constructClassLikeType(arrayOf(connection, service))

    private val FirClassSymbol<*>.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ServerEnvironment.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The environment owning this companion.
    private val FirClassSymbol<*>.environment: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer)
            return (symbol as? FirRegularClassSymbol)?.takeIf { it.isEnvironment }
        }

    companion object Key : GeneratedDeclarationKey()
}
