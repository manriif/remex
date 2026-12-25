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
package remex.compiler.fir.program

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.FirAnonymousFunction
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getBooleanArgument
import org.jetbrains.kotlin.fir.expressions.FirAnonymousFunctionExpression
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.lookupSuperTypes
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex

// What the program checks know of the code building programs: its types and its lambdas.

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

/**
 * Whether the type is the class or one of its subtypes, nullable or not. Nothing, the type of
 * null and of what never returns, is none.
 */
internal fun ConeKotlinType.isA(classId: ClassId, session: FirSession): Boolean {
    val symbol = fullyExpandedType(session).toRegularClassSymbol(session) ?: return false

    if (symbol.classId == classId) {
        return true
    }

    val supertypes = lookupSuperTypes(
        symbol = symbol,
        lookupInterfaces = true,
        deep = true,
        useSiteSession = session
    )

    return supertypes.any { it.lookupTag.classId == classId }
}

internal fun ConeKotlinType.isReference(session: FirSession): Boolean =
    isA(Remex.Reference.reference, session)

context(context: CheckerContext)
internal fun FirExpression.isReference(): Boolean = resolvedType.isReference(context.session)

/**
 * A function building code of a program, like a program body, the body of an If or the branches of
 * a When, whose receiver is a scope of a program.
 */
internal fun FirBasedSymbol<*>.buildsBlock(session: FirSession): Boolean {
    val receiver = (this as? FirCallableSymbol<*>)?.resolvedReceiverType ?: return false
    return receiver.isA(Remex.Client.ExpressionScope.classId, session)
}

/**
 * Whether the checked code is part of a block of a program.
 */
internal fun CheckerContext.insideBlock(): Boolean =
    containingDeclarations.any { it.buildsBlock(session) }

///////////////////////////////////////////////////////////////////////////
// Lambdas
///////////////////////////////////////////////////////////////////////////

/**
 * A lambda around the checked code, with the call it is passed to.
 */
internal class EnclosingLambda(val function: FirAnonymousFunction, val call: FirFunctionCall?) {

    /**
     * How the body runs as a task of its own, like the body of Launch, or null when it runs in
     * the task around it.
     */
    fun task(session: FirSession): TaskBody? {
        val call = call ?: return null

        val parameter = call.resolvedArgumentMapping?.entries
            ?.firstOrNull { [argument, _] -> argument.passes(function) }
            ?.value
            ?: return null

        val annotation = parameter.getAnnotationByClassId(
            Remex.Annotation.TaskBody.classId,
            session
        ) ?: return null

        return TaskBody(annotation.getBooleanArgument(Suspending) ?: true)
    }

    /**
     * The function the lambda is passed to, like For.
     */
    val callee: Name?
        get() = call?.calleeReference?.name
}

internal class TaskBody(val suspending: Boolean)

/**
 * The lambdas around the checked code, the innermost first.
 */
internal fun CheckerContext.enclosingLambdas(): List<EnclosingLambda> {
    val elements = containingElements

    return elements.indices.reversed().mapNotNull { index ->
        val function = elements[index] as? FirAnonymousFunction ?: return@mapNotNull null

        val call = elements.subList(0, index).lastOrNull { it is FirFunctionCall }
            as? FirFunctionCall

        val passed = call?.arguments?.any { it.passes(function) } == true
        EnclosingLambda(function, call.takeIf { passed })
    }
}

private fun FirExpression.passes(function: FirAnonymousFunction): Boolean =
    (this as? FirAnonymousFunctionExpression)?.anonymousFunction == function

private val Suspending = Name.identifier("suspending")
