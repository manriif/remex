package remex.compiler.fir.environment

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ClientEnvironment
import remex.compiler.fir.classLiterals
import remex.compiler.fir.service.ClientServiceNames
import remex.compiler.fir.service.withDependencies

/**
 * Gives an environment the Provider of each client service it lists and of those they depend on,
 * the builtin ones included.
 */
internal class ClientEnvironmentSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientEnvironment.predicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass && declaration.isEnvironment

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val existing = resolvedSupertypes.mapNotNull { it.coneType.classId }

        val listed = typeResolver.classLiterals(
            declaration = classLikeDeclaration,
            annotation = ClientEnvironment.classId,
            session = session
        ).mapNotNull { it.classId }

        // The services the listed ones depend on come with them.
        val clientServices = Remex.Client.Service.builtinClientServices +
                session.withDependencies(listed, Remex.Annotation.ClientService.classId)

        val providers = clientServices.distinct().map { clientService ->
            val provider = clientService.createNestedClassId(ClientServiceNames.provider)
            provider.constructClassLikeType()
        }

        return providers.filter { it.classId !in existing }
    }

    private val FirClassLikeDeclaration.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ClientEnvironment.predicate, this)
}
