package shuttle.plugins.compiler.fir.service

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

// Where the generated API is written, and the source roots whose client services get one.
internal class ApiGeneration(val output: File, val sources: List<File>)

// Runs once declarations are resolved.
// So it also works while user code calls an API not generated yet.
internal class ClientServiceApiExtension(session: FirSession, generation: ApiGeneration) :
    FirAdditionalCheckersExtension(session) {

    private val writer = ClientServiceApiWriter(generation)

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {

        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> =
            setOf(writer)
    }
}

private class ClientServiceApiWriter(private val generation: ApiGeneration) :
    FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Shuttle.Annotation.ClientService.classId, session)) {
            return
        }

        val path = context.containingFile?.path?.let(::File) ?: return

        if (generation.sources.none { path.startsWith(it) }) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return

        ClientServiceApi(session, declaration.symbol.classId, service).files()
            .forEach { it.writeTo(generation.output) }
    }
}
