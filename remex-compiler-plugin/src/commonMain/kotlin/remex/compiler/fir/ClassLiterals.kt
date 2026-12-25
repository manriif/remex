/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.expressions.FirAnnotationCall
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.UnresolvedExpressionTypeAccess
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension.TypeResolveService
import org.jetbrains.kotlin.fir.resolve.ScopeSession
import org.jetbrains.kotlin.fir.resolve.providers.firProvider
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.createImportingScopes
import org.jetbrains.kotlin.fir.scopes.getSingleClassifier
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.builder.buildUserTypeRef
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.impl.FirQualifierPartImpl
import org.jetbrains.kotlin.fir.types.impl.FirTypeArgumentListImpl
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * Annotation arguments are not resolved yet when supertypes are computed, so class literals
 * are resolved here through the type resolver the supertype phase provides. An annotation the
 * plugin does not register is not resolved yet either, so it is skipped, like @Blocking.
 */
internal fun TypeResolveService.classLiterals(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): List<ConeKotlinType> = getClassCalls(declaration, annotation, session)
    .mapNotNull { classLiteral(it) }
    .toList()

/**
 * The class literal of one argument, written by name or at its position.
 */
internal fun TypeResolveService.classLiteral(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession
): ConeKotlinType? {
    val call = declaration.annotations
        .filterIsInstance<FirAnnotationCall>()
        .firstOrNull { it.toAnnotationClassIdSafe(session) == annotation }
        ?: return null

    val arguments = call.argumentList.arguments
    val named = arguments.filterIsInstance<FirNamedArgumentExpression>()

    val expression = named.firstOrNull { it.name == argument }?.expression
        ?: arguments.filter { it !is FirNamedArgumentExpression }.getOrNull(position)
        ?: return null

    return classLiteral(expression)
}

private fun getClassCalls(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): Sequence<FirExpression> = declaration.annotations
    .asSequence()
    .filterIsInstance<FirAnnotationCall>()
    .filter { it.toAnnotationClassIdSafe(session) == annotation }
    .flatMap { it.argumentList.arguments }
    .flatMap { it.unwrapped() }

private fun FirExpression.unwrapped(): List<FirExpression> = when (this) {
    is FirNamedArgumentExpression -> expression.unwrapped()
    is FirGetClassCall -> listOf(this)
    is FirCall -> argumentList.arguments.flatMap { it.unwrapped() }
    else -> listOf(this)
}

private fun TypeResolveService.classLiteral(expression: FirExpression): ConeKotlinType? {
    val target = (expression as? FirGetClassCall)?.argument ?: return null

    if (target is FirResolvedQualifier) {
        return target.namedClassId?.constructClassLikeType()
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

///////////////////////////////////////////////////////////////////////////
// Other files
///////////////////////////////////////////////////////////////////////////

/**
 * A class literal read from a declaration of another file, which may not be resolved yet.
 * The imports of that file resolve it then, like the compiler would.
 */
@OptIn(UnresolvedExpressionTypeAccess::class)
internal fun FirExpression.classIdIn(file: FirFile?): ClassId? {
    val call = this as? FirGetClassCall ?: return null
    val argument = call.argument

    if (argument is FirResolvedQualifier) {
        return argument.namedClassId
    }

    val type = (call.coneTypeOrNull as? ConeClassLikeType)?.typeArguments?.singleOrNull()?.type
    (type as? ConeClassLikeType)?.lookupTag?.classId?.let { return it }

    val names = argument.qualifier() ?: return null
    return file?.let { names.resolveIn(it) }
}

/**
 * The class a qualifier names. Read from its names, which every compiler version exposes, since
 * the IDE may bundle a compiler whose symbol accessor differs.
 */
internal val FirResolvedQualifier.namedClassId: ClassId?
    get() = relativeClassFqName?.let { ClassId(packageFqName, it, isLocal = false) }

/**
 * The first name is a classifier the file sees, or the start of a package.
 * The importing scopes go from the lowest priority to the highest, so an explicit import beats
 * a default one, like remex.stdlib.Error beats kotlin.Error.
 */
internal fun List<Name>.resolveIn(file: FirFile): ClassId? {
    val session = file.moduleData.session
    val scopes = createImportingScopes(file, session, ScopeSession()).asReversed()
    val classifier = scopes.firstNotNullOfOrNull { it.getSingleClassifier(first()) }

    if (classifier is FirClassLikeSymbol<*>) {
        return drop(1).fold(classifier.classId) { classId, name ->
            classId.createNestedClassId(name)
        }
    }

    return (1 until size).firstNotNullOfOrNull { split ->
        val classId = ClassId(
            FqName.fromSegments(take(split).map(Name::asString)),
            FqName.fromSegments(drop(split).map(Name::asString)),
            isLocal = false
        )

        classId.takeIf { session.symbolProvider.getClassLikeSymbolByClassId(it) != null }
    }
}

/**
 * The file declaring a class from source. In the IDE, a module of the project is source too.
 * So the file is looked up in the session of the module declaring the class.
 */
internal fun FirClassLikeSymbol<*>.declaringFile(): FirFile? =
    moduleData.session.firProvider.getFirClassifierContainerFileIfAny(classId)
