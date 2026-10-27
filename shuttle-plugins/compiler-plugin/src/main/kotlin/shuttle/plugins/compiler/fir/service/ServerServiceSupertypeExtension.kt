package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isCompanion
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ServerService
import shuttle.plugins.compiler.fir.classLiterals

// Gives a server service its service supertype, and its companion the factory supertype.
// The generated functions interface is added once it exists.
// So the API generation does not need it.
internal class ServerServiceSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerService.predicate)
        register(ServerService.parentPredicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                (declaration.isServerService || declaration.isServerServiceCompanion)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val classId = classLikeDeclaration.symbol.classId
        val existing = resolvedSupertypes.mapNotNull { it.coneType.classId }

        val supertypes = if (classLikeDeclaration.isServerService) {
            val functions = ServerServiceNames.functions(classId)
                .takeIf { session.symbolProvider.getClassLikeSymbolByClassId(it) != null }
                ?.constructClassLikeType()

            val services = typeResolver.classLiterals(
                declaration = classLikeDeclaration,
                annotation = ServerService.classId,
                session = session
            )

            services + listOfNotNull(functions)
        } else {
            val serverService = classId.outerClassId ?: return emptyList()

            listOf(
                Shuttle.Server.Service.ServerServiceFactory.classId.constructClassLikeType(
                    arrayOf(serverService.constructClassLikeType())
                )
            )
        }

        return supertypes.filter { it.classId !in existing }
    }

    private val FirClassLikeDeclaration.isServerService: Boolean
        get() = session.predicateBasedProvider.matches(ServerService.predicate, this)

    private val FirClassLikeDeclaration.isServerServiceCompanion: Boolean
        get() = this is FirRegularClass && isCompanion &&
                session.predicateBasedProvider.matches(ServerService.parentPredicate, this)
}
