package shuttle.plugins.compiler.fir.environment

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
import shuttle.plugins.compiler.Shuttle.Annotation.ClientEnvironment
import shuttle.plugins.compiler.fir.classLiterals
import shuttle.plugins.compiler.fir.service.ClientServiceNames
import shuttle.plugins.compiler.fir.service.withDependencies

// Gives an environment the Provider of each client service it lists, the builtin ones included,
// and its companion the factory supertype.
internal class ClientEnvironmentSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientEnvironment.predicate)
        register(ClientEnvironment.parentPredicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                (declaration.isEnvironment || declaration.isEnvironmentCompanion)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val classId = classLikeDeclaration.symbol.classId
        val existing = resolvedSupertypes.mapNotNull { it.coneType.classId }

        val supertypes = if (classLikeDeclaration.isEnvironment) {
            val listed = typeResolver.classLiterals(
                declaration = classLikeDeclaration,
                annotation = ClientEnvironment.classId,
                session = session
            ).mapNotNull { it.classId }

            // The services the listed ones depend on come with them.
            val clientServices = Shuttle.Client.Service.builtinClientServices +
                    session.withDependencies(listed, Shuttle.Annotation.ClientService.classId)

            clientServices.distinct().map { clientService ->
                val provider = clientService.createNestedClassId(ClientServiceNames.provider)
                provider.constructClassLikeType()
            }
        } else {
            val environment = classId.outerClassId ?: return emptyList()

            listOf(
                Shuttle.Client.ClientEnvironmentFactory.classId.constructClassLikeType(
                    arrayOf(environment.constructClassLikeType())
                )
            )
        }

        return supertypes.filter { it.classId !in existing }
    }

    private val FirClassLikeDeclaration.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ClientEnvironment.predicate, this)

    private val FirClassLikeDeclaration.isEnvironmentCompanion: Boolean
        get() = this is FirRegularClass && isCompanion &&
                session.predicateBasedProvider.matches(ClientEnvironment.parentPredicate, this)
}
