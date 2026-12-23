package remex.compiler.fir.service.check

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.service.signatureFunctions

/**
 * A flow function returns its flow, which runs when collected, so it does not suspend, like in
 * Kotlin. Its elements cross like the outputs of functions. An absent flow is an empty one, and
 * Remex flows are cold, so a hot one is never declared.
 */
internal object FlowCheck : ServiceCheck {

    private val Hot = Kotlinx.Coroutines.Flow.hot.toList()
    private val TypeParameter = Remex.Annotation.TypeParameter.classId

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session

        // The description takes the elements through a collector, its input ends with it.
        service.description.functions.filter { it.flow }.forEach { function ->
            val collector = function.inputFields.lastOrNull()?.takeIf { field ->
                !field.isMarkedNullable && field.classId == Kotlinx.Coroutines.Flow.flowCollector
            }

            val element = collector?.typeArguments?.singleOrNull()?.type
                ?.fullyExpandedType() as? ConeClassLikeType

            // A value of a type parameter crosses like a value of its type argument.
            val emitted = element != null && (element.classId == TypeParameter ||
                    ModelTwin.element(element, session) is TwinField.Mapped &&
                    Crossing.FunctionResult.refuses(element, session) == null)

            val problem = when {
                function.kind != Regular && function.kind != Extension -> "must be a function"
                function.operator -> "cannot be an operator"
                !emitted -> "must emit a type a function can return"
                else -> null
            }

            if (problem != null) {
                report(service, function.source, function.marker, function.displayName, problem)
            }
        }

        val declared = service.declaration.symbol.signatureFunctions(session, markers = emptyList())

        declared.forEach { function ->
            val output = function.output

            val problem = when {
                output.classId == Kotlinx.Coroutines.Flow.flow && output.nullable ->
                    "cannot return a nullable Flow, an empty one stands for no element"

                function.flow && function.suspend ->
                    "must not suspend, its flow runs when it is collected"

                else -> null
            }

            if (problem != null) {
                report(service, function.source, marker = null, function.displayName, problem)
            }

            val types = listOfNotNull(function.receiver, output) + function.parameters.map {
                it.second
            }

            if (types.any { it.holdsMarker(Hot) }) {
                reporter.reportOn(service.sourceOf(function.source), RemexErrors.HOT_FLOW)
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun report(
        service: CheckedService,
        source: KtSourceElement?,
        marker: ClassId?,
        name: String,
        problem: String
    ) {
        val written = service.sourceOf(source, marker)
        reporter.reportOn(written, RemexErrors.INVALID_FLOW, name, problem)
    }
}
