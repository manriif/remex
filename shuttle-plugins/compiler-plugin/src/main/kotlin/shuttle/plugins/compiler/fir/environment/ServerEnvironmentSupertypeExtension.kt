package shuttle.plugins.compiler.fir.environment

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirDeclarationDataKey
import org.jetbrains.kotlin.fir.declarations.FirDeclarationDataRegistry
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.Shuttle.Annotation.ServerEnvironment
import shuttle.plugins.compiler.fir.classLiterals
import shuttle.plugins.compiler.fir.service.withDependencies

// Adds no supertype. It reads the services of an environment and their dependencies in the
// supertype phase, the only one that resolves class literals before any call needs the
// companion invoke.
// An untyped declaration calling invoke resolves before annotation arguments are.
internal class ServerEnvironmentSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerEnvironment.predicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                session.predicateBasedProvider.matches(ServerEnvironment.predicate, declaration)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val listed = typeResolver.classLiterals(
            declaration = classLikeDeclaration,
            annotation = ServerEnvironment.classId,
            session = session
        ).mapNotNull { it.classId }

        // The services the listed ones depend on come with them.
        classLikeDeclaration.serverServices = session.withDependencies(
            listed = listed,
            annotation = Shuttle.Annotation.ServerService.classId
        )

        return emptyList()
    }
}

private object ServerServicesKey : FirDeclarationDataKey()

// The server services an environment lists, in order.
internal var FirClassLikeDeclaration.serverServices: List<ClassId>?
    by FirDeclarationDataRegistry.data(ServerServicesKey)
