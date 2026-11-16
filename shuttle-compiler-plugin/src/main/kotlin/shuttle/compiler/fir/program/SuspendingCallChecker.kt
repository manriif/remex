package shuttle.compiler.fir.program

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.references.toResolvedFunctionSymbol
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors

// A server lambda that is not suspend runs without suspending, like in Kotlin, so its body cannot
// call a suspending function. The tasks it launches may.
internal object SuspendingCallChecker : FirFunctionCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val session = context.session
        val function = expression.calleeReference.toResolvedFunctionSymbol() ?: return

        if (Shuttle.Annotation.Suspending.classId !in function.resolvedAnnotationClassIds) {
            return
        }

        val task = context.enclosingLambdas().firstNotNullOfOrNull { it.task(session) }

        if (task?.suspending == false) {
            reporter.reportOn(
                expression.calleeReference.source,
                ShuttleErrors.SUSPENDING_CALL_IN_LAMBDA,
                function.name
            )
        }
    }
}
