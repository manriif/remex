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
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirThisReceiverExpressionChecker
import org.jetbrains.kotlin.fir.expressions.FirThisReceiverExpression
import org.jetbrains.kotlin.fir.symbols.impl.FirReceiverParameterSymbol
import remex.compiler.fir.RemexErrors

/**
 * A block writes its program in order, so the scope of an outer block, like this@program inside an
 * If, would write into the outer block in the middle of the inner one. The DSL marker already
 * hides it, unless it is named.
 */
internal object OuterScopeChecker : FirThisReceiverExpressionChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirThisReceiverExpression) {
        if (expression.isImplicit) {
            return
        }

        val session = context.session
        val bound = expression.calleeReference.boundSymbol
        val owner = (bound as? FirReceiverParameterSymbol)?.containingDeclarationSymbol ?: bound

        if (owner == null || !owner.buildsBlock(session)) {
            return
        }

        val innermost = context.containingDeclarations.lastOrNull { it.buildsBlock(session) }

        if (innermost != null && innermost != owner) {
            reporter.reportOn(expression.source, RemexErrors.OUTER_SCOPE)
        }
    }
}
