package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isCompanion
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef

// Adds the adapter supertypes to companion objects written by the user.
internal class AdapterSupertypeExtension(session: FirSession) : FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        Twin.all.forEach { twin -> register(twin.parentPredicate) }
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass && declaration.isCompanion && declaration.twins.isNotEmpty()

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val model = classLikeDeclaration.symbol.classId.outerClassId ?: return emptyList()

        return classLikeDeclaration.twins.flatMap { twin -> twin.supertypes(model) }
    }

    private val FirClassLikeDeclaration.twins: List<Twin>
        get() = Twin.all.filter { twin -> session.predicateBasedProvider.matches(twin.parentPredicate, this) }
}
