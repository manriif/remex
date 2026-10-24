package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle

// A service is resolved by the time checkers run, even from source, so the reconstruction of each
// fault is checked here rather than through a generated interface.
internal object ClientServiceChecker :
    FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Shuttle.Annotation.ClientService.classId, session)) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return
        val functions = mutableListOf<FirNamedFunctionSymbol>()

        declaration.processAllDeclarations(session) { symbol ->
            (symbol as? FirNamedFunctionSymbol)?.let(functions::add)
        }

        val throwable = StandardClassIds.Throwable.constructClassLikeType()

        service.faults.forEach { fault ->
            val reconstructed = functions.any { function ->
                val parameters = function.valueParameterSymbols

                function.name == fault.name &&
                        parameters.size == 2 &&
                        parameters[0].resolvedReturnType.classId == fault.model &&
                        parameters[1].resolvedReturnType.classId == StandardClassIds.Throwable &&
                        parameters[1].resolvedReturnType.isMarkedNullable &&
                        function.resolvedReturnType.isSubtypeOf(throwable, session)
            }

            if (!reconstructed) {
                reporter.reportOn(
                    declaration.source,
                    ClientServiceErrors.MISSING_FAULT_RECONSTRUCTION,
                    fault.name,
                    fault.model
                )
            }
        }
    }
}
