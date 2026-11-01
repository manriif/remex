package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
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
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle.Annotation.ServerService
import shuttle.plugins.compiler.Shuttle.Server.Service.ServerServiceFactory
import shuttle.plugins.compiler.Shuttle.Server.Service.ServerServiceRegistrars
import shuttle.plugins.compiler.fir.isCompanion
import shuttle.plugins.compiler.fir.isGeneratedBy

// Declares the factory companion of a server service, which registers the entries of an instance.
internal class ServerServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerService.predicate)
    }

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

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (!classSymbol.isCompanion || classSymbol.serverService == null) {
            return emptySet()
        }

        return setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ServerServiceFactory.install)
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

    // override fun install(registrars: ServerServiceRegistrars, service: ServerService)
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val serverService = owner.serverService ?: return emptyList()

        if (!owner.isCompanion || callableId.callableName != ServerServiceFactory.install) {
            return emptyList()
        }

        val returnType = StandardClassIds.Unit.constructClassLikeType()

        val install = createMemberFunction(owner, Key, callableId.callableName, returnType) {
            status { isOverride = true }
            valueParameter(ServerServiceNames.registrars, ServerServiceRegistrars.classId.type())
            valueParameter(ServerServiceNames.service, serverService.classId.type())
        }

        return listOf(install.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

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
