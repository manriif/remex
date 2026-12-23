package remex.compiler.fir.service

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
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ClientService

/**
 * Gives a client service its faults and inline functions supertypes, and its companion the
 * factory supertype. The service is not a supertype, like for server services.
 */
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
            listOfNotNull(
                typeResolver.faults(classLikeDeclaration, ClientService.classId, session),
                ClientServiceNames.inlines(classId).constructClassLikeType()
            )
        } else {
            val service = classId.outerClassId ?: return emptyList()
            val stub = service.createNestedClassId(ClientServiceNames.stub)

            listOf(
                Remex.Client.Service.ClientStubFactory.classId.constructClassLikeType(
                    arrayOf(service.constructClassLikeType(), stub.constructClassLikeType())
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
