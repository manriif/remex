package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import shuttle.compiler.fir.ShuttleErrors

// An inline function takes and returns types with a reference in programs.
internal object InlineCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        service.description.inlines.filter { !it.supported }.forEach { inline ->
            reporter.reportOn(
                service.sourceOf(inline.source),
                ShuttleErrors.UNSUPPORTED_INLINE_TYPE,
                inline.name.asString()
            )
        }
    }
}
