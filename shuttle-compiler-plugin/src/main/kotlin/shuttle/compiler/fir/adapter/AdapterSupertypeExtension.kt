package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import shuttle.compiler.fir.isObjectModel
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.isSealedCase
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
import shuttle.compiler.fir.isAbstractModel

internal class AdapterSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        Twin.All.forEach {
            register(it.parentPredicate)
            register(it.predicate)
        }
    }

    // A declared companion adapts its model. An object model has no companion, it adapts itself.
    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass && declaration.twins.isNotEmpty() &&
                (declaration.isCompanion || declaration.symbol.isObjectModel)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val declaration = classLikeDeclaration.symbol

        val model = if (declaration.isObjectModel(classLikeDeclaration)) {
            declaration.classId
        } else {
            declaration.classId.outerClassId ?: return emptyList()
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>
            ?: return emptyList()

        val twins = classLikeDeclaration.twins
        val sealed = symbol.isSealedModel(session)
        val case = symbol.isSealedCase(session)

        return twins.flatMap { it.supertypes(model, symbol.isAbstractModel, sealed) } +
                sealedSupertypes(model, twins, sealed, case)
    }

    // The twins of the model a companion adapts, or of an object model itself.
    private val FirClassLikeDeclaration.twins: List<Twin>
        get() = Twin.All.filter { twin ->
            val predicate = if (this is FirRegularClass && isCompanion) {
                twin.parentPredicate
            } else {
                twin.predicate
            }

            session.predicateBasedProvider.matches(predicate, this)
        }

    private fun FirClassLikeSymbol<*>.isObjectModel(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass && !declaration.isCompanion &&
                (this as? FirClassSymbol<*>)?.isObjectModel == true
}
