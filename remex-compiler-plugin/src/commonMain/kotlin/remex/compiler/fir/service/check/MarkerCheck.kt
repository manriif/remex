package remex.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import remex.compiler.fir.RemexErrors
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

/**
 * The server functions of each marker are an interface named like it, so two markers never share
 * a name.
 */
internal object MarkerCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val markers = service.classEntries(ServiceAnnotation.resources, position = 4) +
                service.classEntries(ServiceAnnotation.handles, position = 5)

        markers.groupBy { [marker, _] -> marker.shortClassName }.forEach { [name, same] ->
            same.drop(1).forEach { [_, source] ->
                reporter.reportOn(source, RemexErrors.MARKER_INTERFACE_CLASH, name)
            }
        }
    }
}
