package remex.compiler.fir.service.api

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import remex.compiler.Remex
import remex.compiler.fir.service.implementedService
import remex.compiler.fir.service.implementedServiceId
import java.io.File

/**
 * Where the generated API is written, and the source roots whose client services get one.
 */
internal class ApiGeneration(val output: File, val sources: List<File>)

/**
 * Runs once declarations are resolved.
 * So it also works while user code calls an API not generated yet.
 */
internal class ClientServiceApiExtension(session: FirSession, generation: ApiGeneration) :
    FirAdditionalCheckersExtension(session) {

    private val writer = ClientServiceApiWriter(generation)

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {

        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> =
            setOf(writer)
    }
}

private class ClientServiceApiWriter(private val generation: ApiGeneration) :
    FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Remex.Annotation.ClientService.classId, session)) {
            return
        }

        val path = context.containingFile?.path?.let(::File) ?: return

        if (generation.sources.none { path.startsWith(it) }) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return
        val serviceId = declaration.symbol.implementedServiceId(session) ?: return

        ClientServiceApi(session, declaration.symbol.classId, serviceId, service).files()
            .forEach { it.writeTo(generation.output) }
    }
}
