package shuttle.compiler.fir.program

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirStringConcatenationCallChecker
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirStringConcatenationCall
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.types.isString
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.compiler.fir.ShuttleErrors

// A reference stands for a value of the running program, so it has no Kotlin text while the
// program is built. ToString() gives its text inside the program.

// reference.toString() and "text" + reference.
internal object ReferenceToStringChecker : FirFunctionCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val name = expression.calleeReference.name

        if (name == OperatorNameConventions.TO_STRING && expression.arguments.isEmpty()) {
            val receiver = expression.dispatchReceiver ?: expression.extensionReceiver

            if (receiver?.isReference() == true) {
                reporter.reportOn(receiver.source, ShuttleErrors.REFERENCE_TO_STRING)
            }
        }

        if (name == OperatorNameConventions.PLUS) {
            val text = expression.dispatchReceiver?.resolvedType?.isString == true

            if (text) {
                expression.arguments.filter { it.isReference() }
                    .forEach { reporter.reportOn(it.source, ShuttleErrors.REFERENCE_TO_STRING) }
            }
        }
    }
}

// "$reference" and "${reference}".
internal object ReferenceTemplateChecker : FirStringConcatenationCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirStringConcatenationCall) {
        expression.arguments.filter { it.isReference() }
            .forEach { reporter.reportOn(it.source, ShuttleErrors.REFERENCE_TO_STRING) }
    }
}

context(context: CheckerContext)
private fun FirExpression.isReference(): Boolean = resolvedType.isReference(context.session)
