package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.service.ServiceFunction
import shuttle.compiler.fir.service.ServiceType

// An operator extension follows the Kotlin operator of its name.
internal object OperatorCheck : ServiceCheck {

    private val UnaryOperators = setOf("unaryPlus", "unaryMinus", "not", "inc", "dec")

    private val BinaryOperators = setOf(
        "plus", "minus", "times", "div", "rem", "compareTo", "contains", "rangeTo", "rangeUntil"
    )

    private val Operators = UnaryOperators + BinaryOperators + "get" + "set" + "invoke"

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        service.description.functions.filter { it.operator }.forEach { function ->
            val name = function.name.asString()
            val arguments = function.arguments(service.session)

            val problem = when {
                function.kind != Extension -> "must be an extension"
                name !in Operators -> "is not one of ${Operators.joinToString()}"
                name in UnaryOperators && arguments != 0 -> "takes its receiver only"
                name in BinaryOperators && arguments != 1 -> "takes its receiver and one argument"
                name == "get" && arguments < 1 -> "takes its receiver and at least one argument"

                // Programs increment references, which have no subtypes.
                (name == "inc" || name == "dec") && function.output != function.input ->
                    "must return the type of its receiver"

                name == "compareTo" && function.output.builtin != StandardClassIds.Int ->
                    "must return Int"

                name == "contains" && function.output.builtin != StandardClassIds.Boolean ->
                    "must return Boolean"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    ShuttleErrors.INVALID_OPERATOR,
                    function.displayName,
                    problem
                )
            }
        }
    }

    // The arguments an extension takes after its receiver, the first field of its input model.
    private fun ServiceFunction.arguments(session: FirSession): Int = when (input) {
        is ServiceType.Model -> (inputFields(session).size - 1).coerceAtLeast(0)
        else -> 0
    }

    private val ServiceType.builtin: ClassId?
        get() = (this as? ServiceType.Builtin)?.value
}
