package shuttle.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import shuttle.compiler.Shuttle

// A suspend function chooses its own context, like in Kotlin, so it is never marked blocking.
internal object BlockingChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    @OptIn(DirectDeclarationsAccess::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val blocking = Shuttle.Annotation.Blocking.classId

        declaration.declarations.filterIsInstance<FirNamedFunction>().forEach { function ->
            val annotation = function.getAnnotationByClassId(blocking, context.session)

            if (annotation != null && function.status.isSuspend) {
                reporter.reportOn(annotation.source, ServiceErrors.BLOCKING_SUSPEND, function.name)
            }
        }
    }
}
