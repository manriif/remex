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
