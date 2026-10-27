package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import shuttle.plugins.compiler.Shuttle
import java.io.File

// Writes the functions interface of each server service, like ClientServiceApiExtension.
internal class ServerServiceApiExtension(session: FirSession, generation: ApiGeneration) :
    FirAdditionalCheckersExtension(session) {

    private val writer = ServerServiceApiWriter(generation)

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {

        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> =
            setOf(writer)
    }
}

private class ServerServiceApiWriter(private val generation: ApiGeneration) :
    FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Shuttle.Annotation.ServerService.classId, session)) {
            return
        }

        val path = context.containingFile?.path?.let(::File) ?: return

        if (generation.sources.none { path.startsWith(it) }) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return
        val internal = declaration.status.visibility == Visibilities.Internal

        ServerServiceApi(session, declaration.symbol.classId, internal, service).file()
            ?.writeTo(generation.output)
    }
}
