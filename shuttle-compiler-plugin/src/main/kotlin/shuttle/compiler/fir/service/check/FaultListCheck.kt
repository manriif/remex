package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation
import shuttle.compiler.fir.service.faultName

// The faults a service lists form a tree rooted in shuttle.stdlib.Throwable. A fault is named
// after its class, so two faults never share a name.
internal object FaultListCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val faults = service.description.faults.associateBy { it.model }
        val entries = service.classEntries(ServiceAnnotation.faults, position = 1)

        entries.forEach { (model, source) ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model)

            if (symbol?.hasAnnotation(Shuttle.Annotation.Fault.classId, session) != true) {
                reporter.reportOn(source, ShuttleErrors.NOT_A_FAULT, model)
                return@forEach
            }

            val parent = faults[model]?.parent ?: return@forEach
            val builtin = parent.packageFqName == Shuttle.Stdlib.fqn

            if (parent !in faults && !builtin) {
                reporter.reportOn(source, ShuttleErrors.FAULT_PARENT_NOT_LISTED, model, parent)
            }
        }

        entries.groupBy { (model, _) -> faultName(model.shortClassName) }.forEach { (name, same) ->
            same.drop(1).forEach { (_, source) ->
                reporter.reportOn(source, ShuttleErrors.DUPLICATE_FAULT_NAME, name)
            }
        }
    }
}
