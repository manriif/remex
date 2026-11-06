package shuttle.plugins.compiler.fir.environment

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ServerEnvironment
import shuttle.plugins.compiler.fir.isCompanion
import shuttle.plugins.compiler.fir.isGeneratedBy

// Declares operator fun invoke(serverService, ...): ServerEnvironmentFactory on the companion
// of an environment, with one parameter per listed server service.
internal class ServerEnvironmentDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerEnvironment.predicate)
    }

    // Reads the declared companion directly.
    // Resolving it would re-enter the companion generation phase.
    @OptIn(SymbolInternals::class)
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isEnvironment &&
                classSymbol.companionObjectSymbol == null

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

        val returnType = Shuttle.Server.ServerEnvironmentFactory.classId.constructClassLikeType()

        val invoke = createMemberFunction(owner, Key, callableId.callableName, returnType) {
            status { isOperator = true }

            serverServices.forEach { serverService ->
                valueParameter(
                    name = ServerEnvironmentNames.service(serverService),
                    type = serverService.constructClassLikeType(),
                    hasDefaultValue = serverService.isConstructible
                )
            }
        }

        return listOf(invoke.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // A server service built without arguments is a default the caller may leave out.
    private val ClassId.isConstructible: Boolean
        get() {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
                as? FirRegularClassSymbol
                ?: return false

            val constructors = mutableListOf<FirConstructorSymbol>()

            symbol.processAllDeclarations(session) { declaration ->
                (declaration as? FirConstructorSymbol)?.let(constructors::add)
            }

            return constructors.any { it.valueParameterSymbols.isEmpty() }
        }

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
