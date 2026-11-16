package shuttle.compiler.fir.program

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
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors

// A task runs apart from the loop around it, like the body of Launch or a server lambda. It cannot
// jump out of the loop, and the loop moves on while it runs, so it cannot read the current element
// of a flow either.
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
            expression.resolvedType.isA(Shuttle.Client.LoopControl.classId, session) -> {
                reporter.reportOn(expression.source, ShuttleErrors.LOOP_CONTROL_IN_TASK)
            }

            loop.callee == For && loop.overFlow(session) -> {
                reporter.reportOn(expression.source, ShuttleErrors.FLOW_ELEMENT_IN_TASK)
            }
        }
    }

    // A For over a flow takes the flow first.
    private fun EnclosingLambda.overFlow(session: FirSession): Boolean {
        val flow = call?.arguments?.firstOrNull() ?: return false
        return flow.resolvedType.isA(Shuttle.Reference.flow, session)
    }
}
