package shuttle.plugins.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassId
import org.jetbrains.kotlin.fir.expressions.FirAnnotationCall
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension.TypeResolveService
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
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
): List<ConeKotlinType> = getClassCalls(declaration, annotation, session)
    .mapNotNull { classLiteral(it) }
    .toList()

// The class literals of an annotation by source offset, for a reader of the raw annotation.
// Nested calls are included, like the Function entries of a service.
internal fun TypeResolveService.classLiteralsByOffset(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): Map<Int, ClassId> = getClassCalls(declaration, annotation, session)
    .mapNotNull { call ->
        val offset = call.source?.startOffset ?: return@mapNotNull null
        val classId = (classLiteral(call) as? ConeClassLikeType)?.lookupTag?.classId

        classId?.let { offset to it }
    }
    .toMap()

private fun getClassCalls(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): Sequence<FirExpression> = declaration.annotations
    .asSequence()
    .filterIsInstance<FirAnnotationCall>()
    .filter { it.toAnnotationClassId(session) == annotation }
    .flatMap { it.argumentList.arguments }
    .flatMap { it.unwrapped() }

private fun FirExpression.unwrapped(): List<FirExpression> = when (this) {
    is FirNamedArgumentExpression -> expression.unwrapped()
    is FirCollectionLiteral -> argumentList.arguments.flatMap { it.unwrapped() }
    is FirGetClassCall -> listOf(this)
    is FirCall -> argumentList.arguments.flatMap { it.unwrapped() }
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
