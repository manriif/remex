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

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.declarations.FirAnonymousFunction
import org.jetbrains.kotlin.fir.expressions.FirAnonymousFunctionExpression
import org.jetbrains.kotlin.fir.expressions.FirBlock
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirReturnExpression
import org.jetbrains.kotlin.fir.expressions.FirThisReceiverExpression
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.references.toResolvedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirReceiverParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.isUnit
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.unwrapFakeOverrides
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.util.OperatorNameConventions.PROVIDE_DELEGATE
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * Kotlin's when on an enum, a sealed class or a Boolean covers every value or has an else, as a
 * statement too. The When of a program does the same, which the client checks when it builds the
 * program. The branches that the source shows are checked here, earlier: one counts when it takes
 * values of the subject and nothing else, like Is on entries. A When whose branches the source does
 * not all show, like those a Kotlin loop writes, is left to the client.
 *
 * A branch written without a body waits for its guard, so one left as a statement is no branch.
 */
internal object ExhaustiveWhenChecker : FirFunctionCallChecker(Common) {

    private val Flow = Remex.Client.Dsl.Flow

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val result = expression.resolvedType.classId
        val branch = result == Flow.whenBranch || result == Flow.whenCaseBranch

        // Every call goes through here, and nearly none builds a When.
        if (!branch && result != Flow.exhaustiveWhen) {
            return
        }

        val parent = context.parentOf(expression)

        if (branch) {
            if (parent.holdsStatement()) {
                reporter.reportOn(expression.source, RemexErrors.BRANCH_WITHOUT_BODY)
            }

            return
        }

        // A When kept in a Kotlin variable, or given to a function, may still take its Else.
        if (!parent.holdsStatement() && !parent.holdsValueOf(expression)) {
            return
        }

        val argument = expression.arguments.lastOrNull()?.unwrapArgument()
        val lambda = (argument as? FirAnonymousFunctionExpression)?.anonymousFunction ?: return
        val scope = lambda.symbol.resolvedReceiverType ?: return
        val subject = WhenSubject.of(scope, context.session) ?: return
        val missing = WhenBranches(lambda, subject, context.session).missing() ?: return

        if (missing.isNotEmpty()) {
            val source = expression.calleeReference.source
            reporter.reportOn(source, RemexErrors.NON_EXHAUSTIVE_WHEN, missing.joinToString())
        }
    }

    // The element that holds the checked one, which is the last of those being checked.
    private fun CheckerContext.parentOf(element: FirElement): FirElement? {
        val elements = containingElements
        val index = elements.lastIndexOf(element)

        return elements.getOrNull(if (index < 0) elements.lastIndex else index - 1)
    }

    // A statement of a block, or the last one of a lambda that gives nothing, whose value Kotlin
    // returns and drops.
    private fun FirElement?.holdsStatement(): Boolean = when (this) {
        is FirBlock -> true

        is FirReturnExpression -> {
            val last = source?.kind is KtFakeSourceElementKind.ImplicitReturn.FromLastStatement
            last && target.labeledElement.returnTypeRef.coneType.isUnit
        }

        else -> false
    }

    // The variable that by declares reads the value of the When as it is.
    private fun FirElement?.holdsValueOf(expression: FirFunctionCall): Boolean =
        this is FirFunctionCall && calleeReference.name == PROVIDE_DELEGATE &&
                explicitReceiver == expression
}

///////////////////////////////////////////////////////////////////////////
// Branches
///////////////////////////////////////////////////////////////////////////

/**
 * The branches that the scope of a When writes, as its source shows them.
 */
private class WhenBranches(
    private val lambda: FirAnonymousFunction,
    private val subject: WhenSubject,
    private val session: FirSession
) {

    private val flow = Remex.Client.Dsl.Flow

    // The branches written as statements of the scope, the only ones that are read.
    private val written = mutableSetOf<FirFunctionCall>()

    /**
     * Names the values that the branches leave out, or null when the source does not show every
     * branch.
     */
    fun missing(): List<String>? {
        val taken = mutableSetOf<Int>()
        var absent = false

        lambda.body?.statements.orEmpty().forEach { statement ->
            val expression = (statement as? FirReturnExpression)?.result ?: statement
            val call = expression as? FirFunctionCall
            val function = call?.function() ?: return@forEach
            val owner = function.callableId.classId
            val first = function.valueParameterSymbols.firstOrNull()?.resolvedReturnType?.classId

            when (owner) {
                // A guard, which follows the branch it completes.
                flow.whenBranch, flow.whenCaseBranch -> {
                    (call.explicitReceiver as? FirFunctionCall)?.let(written::add)
                }

                !in flow.whenScopes -> Unit

                else -> {
                    written += call

                    when {
                        // An ElseIf, a branch on collections or ranges and one that waits for
                        // its guard take no value for sure.
                        owner == flow.guardedWhenScope || first in Searched || call.waits() -> Unit
                        first == Remex.Client.NullLiterals.classId -> absent = true
                        else -> taken += subject.taken(call, function) ?: return null
                    }
                }
            }
        }

        if (!readable()) {
            return null
        }

        val values = subject.names.filterIndexed { position, _ ->
            position !in taken
        }

        return values + listOfNotNull(NULL.takeIf { subject.nullable && !absent })
    }

    // Whether the scope is only used in ways that the statements read above tell: for its
    // branches, and for the expressions around them. A branch written elsewhere, like in a loop,
    // or a function that takes the scope may add branches that the source does not show here.
    private fun readable(): Boolean {
        val allowed = mutableSetOf<FirElement>()
        var readable = true

        lambda.body?.accept(object : FirVisitorVoid() {

            // The scope itself is an access too, which is read where the one around it tells.
            override fun visitElement(element: FirElement) {
                when (element) {
                    is FirThisReceiverExpression -> readable = element.isRead(allowed) && readable
                    is FirQualifiedAccessExpression -> readable = element.reads(allowed) && readable
                    else -> Unit
                }

                element.acceptChildren(this)
            }
        })

        return readable
    }

    // Tells where the access may read the scope, and whether it is a branch among the statements.
    private fun FirQualifiedAccessExpression.reads(allowed: MutableSet<FirElement>): Boolean {
        val callee = calleeReference.toResolvedCallableSymbol()?.unwrapFakeOverrides()

        // A member is called on the scope it is written in.
        dispatchReceiver?.let(allowed::add)

        // A function that takes the scope of any expression writes no branch.
        if (callee?.resolvedReceiverType?.takesBranches() == false) {
            extensionReceiver?.let(allowed::add)
        }

        val contexts = callee?.contextParameterSymbols.orEmpty()

        contexts.zip(contextArguments).forEach { [parameter, given] ->
            if (!parameter.resolvedReturnType.takesBranches()) {
                allowed += given
            }
        }

        val branch = callee?.callableId?.classId in flow.whenScopes && dispatchReceiver.isScope()
        return !branch || this in written
    }

    private fun FirElement.isRead(allowed: Set<FirElement>): Boolean = !isScope() || this in allowed

    // Whether the element is the scope of the checked When itself.
    private fun FirElement?.isScope(): Boolean {
        val bound = (this as? FirThisReceiverExpression)?.calleeReference?.boundSymbol
        val owner = (bound as? FirReceiverParameterSymbol)?.containingDeclarationSymbol ?: bound

        return owner == lambda.symbol
    }

    private fun ConeKotlinType.takesBranches(): Boolean = isA(flow.guardedWhenScope, session)

    private fun FirFunctionCall.waits(): Boolean {
        val result = resolvedType.classId
        return result == flow.whenBranch || result == flow.whenCaseBranch
    }

    private fun FirFunctionCall.function(): FirFunctionSymbol<*>? =
        calleeReference.toResolvedFunctionSymbol()?.unwrapFakeOverrides()

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val NULL = "Null"

        // What a branch searches for the subject, which the source does not tell the values of.
        val Searched = setOf(
            Remex.Reference.collection,
            ClassId(FqName("kotlin.ranges"), Name.identifier("ClosedRange"))
        )
    }
}
