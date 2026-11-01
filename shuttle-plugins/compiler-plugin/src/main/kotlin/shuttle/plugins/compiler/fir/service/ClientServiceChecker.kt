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

        // An abstract fault is never received, so it is never rebuilt.
        val reconstructions = service.faults.filter { !it.abstract }.associateWith { fault ->
            functions.firstOrNull { function ->
                val parameters = function.valueParameterSymbols

                function.name == fault.name &&
                        parameters.size == 2 &&
                        parameters[0].resolvedReturnType.classId == fault.model &&
                        parameters[1].resolvedReturnType.classId == StandardClassIds.Throwable &&
                        parameters[1].resolvedReturnType.isMarkedNullable &&
                        function.resolvedReturnType.isSubtypeOf(throwable, session)
            }
        }

        reconstructions.forEach { (fault, reconstruction) ->
            if (reconstruction == null) {
                reporter.reportOn(
                    declaration.source,
                    ClientServiceErrors.MISSING_FAULT_RECONSTRUCTION,
                    fault.name,
                    fault.model
                )
            }
        }

        // Programs catch along the fault tree, Kotlin code along the rebuilt types.
        // Both agree when a fault is rebuilt as a subtype of what its parent is rebuilt as.
        reconstructions.forEach { (fault, reconstruction) ->
            val parent = reconstructions.entries.firstOrNull { it.key.model == fault.parent }
            val parentType = parent?.value?.resolvedReturnType ?: return@forEach
            val type = reconstruction?.resolvedReturnType ?: return@forEach

            if (!type.isSubtypeOf(parentType, session)) {
                reporter.reportOn(
                    reconstruction.source,
                    ClientServiceErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
                    fault.name,
                    parent.key.name
                )
            }
        }
    }
}
