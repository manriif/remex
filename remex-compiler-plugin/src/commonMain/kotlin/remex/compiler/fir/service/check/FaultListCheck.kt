package remex.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.faultName
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

/**
 * The faults a service lists form a tree rooted in remex.stdlib.Throwable. A fault is named
 * after its class, so two faults never share a name.
 */
internal object FaultListCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val faults = service.description.faults.associateBy { it.model }
        val entries = service.classEntries(ServiceAnnotation.faults, position = 1)

        entries.forEach { [model, source] ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model)

            if (symbol?.hasAnnotation(Remex.Annotation.Fault.classId, session) != true) {
                reporter.reportOn(source, RemexErrors.NOT_A_FAULT, model)
                return@forEach
            }

            val parent = faults[model]?.parent ?: return@forEach
            val builtin = parent.packageFqName == Remex.Stdlib.fqn

            if (parent !in faults && !builtin) {
                reporter.reportOn(source, RemexErrors.FAULT_PARENT_NOT_LISTED, model, parent)
            }
        }

        entries.groupBy { [model, _] -> faultName(model.shortClassName) }.forEach { [name, same] ->
            same.drop(1).forEach { [_, source] ->
                reporter.reportOn(source, RemexErrors.DUPLICATE_FAULT_NAME, name)
            }
        }
    }
}
