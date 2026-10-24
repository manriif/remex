package shuttle.plugins.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassId
import org.jetbrains.kotlin.fir.expressions.FirAnnotationCall
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension.TypeResolveService
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.builder.buildUserTypeRef
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.impl.FirQualifierPartImpl
import org.jetbrains.kotlin.fir.types.impl.FirTypeArgumentListImpl
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

// Annotation arguments are not resolved yet when supertypes are computed, so class literals
// are resolved here through the type resolver the supertype phase provides.
internal fun TypeResolveService.classLiterals(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): List<ConeKotlinType> =
    declaration.annotations
        .filterIsInstance<FirAnnotationCall>()
        .filter { it.toAnnotationClassId(session) == annotation }
        .flatMap { it.argumentList.arguments }
        .flatMap { argument -> argument.unwrapped() }
        .mapNotNull { argument -> classLiteral(argument) }

private fun FirExpression.unwrapped(): List<FirExpression> = when (this) {
    is FirNamedArgumentExpression -> expression.unwrapped()
    is FirCollectionLiteral -> argumentList.arguments.flatMap { it.unwrapped() }
    else -> listOf(this)
}

private fun TypeResolveService.classLiteral(expression: FirExpression): ConeKotlinType? {
    val target = (expression as? FirGetClassCall)?.argument ?: return null

    if (target is FirResolvedQualifier) {
        return target.qualifierSymbol?.classId?.constructClassLikeType()
    }

    val names = target.qualifier() ?: return null
    val source = target.source ?: return null

    val typeRef = buildUserTypeRef {
        this.source = source
        isMarkedNullable = false
        names.forEach { name ->
            qualifier += FirQualifierPartImpl(null, name, FirTypeArgumentListImpl(null))
        }
    }

    return resolveUserType(typeRef).coneType
}

private fun FirExpression.qualifier(): List<Name>? {
    if (this !is FirPropertyAccessExpression) {
        return null
    }

    val name = calleeReference.name
    val receiver = explicitReceiver ?: return listOf(name)

    return receiver.qualifier()?.plus(name)
}
