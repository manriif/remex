package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isCompanion
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import shuttle.plugins.compiler.fir.isAbstractModel

internal class AdapterSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        Twin.All.forEach { register(it.parentPredicate) }
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass && declaration.isCompanion && declaration.twins.isNotEmpty()

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val model = classLikeDeclaration.symbol.classId.outerClassId ?: return emptyList()
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>
        val abstract = symbol?.isAbstractModel == true

        return classLikeDeclaration.twins.flatMap { it.supertypes(model, abstract) }
    }

    private val FirClassLikeDeclaration.twins: List<Twin>
        get() = Twin.All.filter { twin ->
            session.predicateBasedProvider.matches(twin.parentPredicate, this)
        }
}
