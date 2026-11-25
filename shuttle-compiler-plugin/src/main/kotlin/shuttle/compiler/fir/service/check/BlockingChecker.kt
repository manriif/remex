package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors

// A suspend function chooses its own context, like in Kotlin, so it is never marked blocking.
// Neither is a function returning a flow, which chooses its context with flowOn.
internal object BlockingChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    @OptIn(DirectDeclarationsAccess::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val blocking = Shuttle.Annotation.Blocking.classId

        declaration.declarations.filterIsInstance<FirNamedFunction>().forEach { function ->
            val annotation = function.getAnnotationByClassId(blocking, context.session)

            if (annotation == null) {
                return@forEach
            }

            if (function.status.isSuspend) {
                reporter.reportOn(annotation.source, ShuttleErrors.BLOCKING_SUSPEND, function.name)
            }

            if (function.returnTypeRef.coneType.classId == Kotlinx.Coroutines.Flow.flow) {
                reporter.reportOn(annotation.source, ShuttleErrors.BLOCKING_FLOW, function.name)
            }
        }
    }
}
