package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isCompanion
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ClientService
import shuttle.plugins.compiler.fir.classLiteral

// Gives a client service its service and faults supertypes, and its companion the factory
// supertype. The faults interface is declared by ClientServiceDeclarationExtension.
internal class ClientServiceSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
        register(ClientService.parentPredicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                (declaration.isClientService || declaration.isClientServiceCompanion)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val classId = classLikeDeclaration.symbol.classId
        val existing = resolvedSupertypes.mapNotNull { it.coneType.classId }

        val supertypes = if (classLikeDeclaration.isClientService) {
            // Only the implemented service, the dependencies are other client services.
            val service = typeResolver.classLiteral(
                declaration = classLikeDeclaration,
                annotation = ClientService.classId,
                argument = ClientService.service,
                position = 0,
                session = session
            )

            listOfNotNull(service, ClientServiceNames.faults(classId).constructClassLikeType())
        } else {
            val service = classId.outerClassId ?: return emptyList()

            listOf(
                Shuttle.Client.Service.ClientServiceFactory.classId.constructClassLikeType(
                    arrayOf(service.constructClassLikeType())
                )
            )
        }

        return supertypes.filter { it.classId !in existing }
    }

    private val FirClassLikeDeclaration.isClientService: Boolean
        get() = session.predicateBasedProvider.matches(ClientService.predicate, this)

    private val FirClassLikeDeclaration.isClientServiceCompanion: Boolean
        get() = this is FirRegularClass && isCompanion &&
                session.predicateBasedProvider.matches(ClientService.parentPredicate, this)
}
