package shuttle.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import shuttle.compiler.Shuttle

// A server service binds each resource and each handle of its service exactly once.
// Those of a dependency are bound by the dependency's server service.
internal object ResourceBindingChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = Shuttle.Annotation.ServerService.classId
        val source = declaration.getAnnotationByClassId(annotation, session)?.source ?: return
        val service = declaration.symbol.implementedService(session) ?: return
        val bound = declaration.symbol.listedResourceBindings(session).map { it.first }

        bound.groupBy { it }.filterValues { it.size > 1 }.keys.forEach { resource ->
            reporter.reportOn(source, ServiceErrors.DUPLICATE_RESOURCE_BINDING, resource)
        }

        service.declaredResources.filter { it !in bound }.forEach { resource ->
            reporter.reportOn(source, ServiceErrors.MISSING_RESOURCE_BINDING, resource)
        }

        bound.filter { it !in service.declaredResources }.distinct().forEach { resource ->
            reporter.reportOn(source, ServiceErrors.UNKNOWN_RESOURCE_BINDING, resource)
        }

        val handles = declaration.symbol.listedHandleBindings(session).map { it.first }

        handles.groupBy { it }.filterValues { it.size > 1 }.keys.forEach { handle ->
            reporter.reportOn(source, ServiceErrors.DUPLICATE_HANDLE_BINDING, handle)
        }

        service.declaredHandles.filter { it !in handles }.forEach { handle ->
            reporter.reportOn(source, ServiceErrors.MISSING_HANDLE_BINDING, handle)
        }

        handles.filter { it !in service.declaredHandles }.distinct().forEach { handle ->
            reporter.reportOn(source, ServiceErrors.UNKNOWN_HANDLE_BINDING, handle)
        }
    }
}
