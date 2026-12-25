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

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.references.toResolvedValueParameterSymbol
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * A task runs apart from the loop around it, like the body of Launch or a server lambda. It cannot
 * jump out of the loop, and the loop moves on while it runs, so it cannot read the current element
 * of a flow either.
 */
internal object TaskCrossingChecker : FirPropertyAccessExpressionChecker(Common) {

    private val For = Name.identifier("For")

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirPropertyAccessExpression) {
        val session = context.session
        val parameter = expression.calleeReference.toResolvedValueParameterSymbol() ?: return
        val lambdas = context.enclosingLambdas()

        val declaring = lambdas.indexOfFirst { lambda ->
            lambda.function.valueParameters.any { it.symbol == parameter }
        }

        // Declared by the innermost lambda, or not by a lambda.
        if (declaring <= 0) {
            return
        }

        if (lambdas.subList(0, declaring).none { it.task(session) != null }) {
            return
        }

        val loop = lambdas[declaring]

        when {
            expression.resolvedType.isA(Remex.Client.LoopControl.classId, session) -> {
                reporter.reportOn(expression.source, RemexErrors.LOOP_CONTROL_IN_TASK)
            }

            loop.callee == For && loop.overFlow(session) -> {
                reporter.reportOn(expression.source, RemexErrors.FLOW_ELEMENT_IN_TASK)
            }
        }
    }

    // A For over a flow takes the flow first.
    private fun EnclosingLambda.overFlow(session: FirSession): Boolean {
        val flow = call?.arguments?.firstOrNull() ?: return false
        return flow.resolvedType.isA(Remex.Reference.flow, session)
    }
}
