/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler.fir.service.check

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind.Common
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.classIdIn
import remex.compiler.fir.declaringFile
import remex.compiler.fir.service.annotationClasses
import remex.compiler.fir.service.annotationEntries
import remex.compiler.fir.service.implementedService
import remex.compiler.fir.service.withDependencies

/**
 * A client or server service names one implementation per service its service depends on.
 * An environment gets each service from one class only, the listed ones and their dependencies.
 */
internal object DependencyChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Implementations = listOf(
        Remex.Annotation.ClientService.classId,
        Remex.Annotation.ServerService.classId
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        Implementations.forEach { annotation ->
            val call = declaration.getAnnotationByClassId(annotation, session)

            if (call != null) {
                checkDependencies(declaration, annotation, call.source, session)
            }
        }

        checkEnvironment(
            declaration = declaration,
            environment = Remex.Annotation.ClientEnvironment.classId,
            implementation = Remex.Annotation.ClientService.classId,
            builtins = Remex.Client.Service.builtinClientServices,
            session = session
        )

        checkEnvironment(
            declaration = declaration,
            environment = Remex.Annotation.ServerEnvironment.classId,
            implementation = Remex.Annotation.ServerService.classId,
            builtins = emptyList(),
            session = session
        )
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDependencies(
        declaration: FirRegularClass,
        annotation: ClassId,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val required = declaration.symbol.implementedService(session)?.dependencies.orEmpty()
        val file = declaration.symbol.declaringFile()

        val entries = declaration.symbol.annotationEntries(
            annotation = annotation,
            argument = Remex.Annotation.ClientService.dependencies,
            position = 1,
            session = session
        )

        // Each implementation listed, where it is written.
        val provided = entries.mapNotNull { entry ->
            entry.classIdIn(file)?.let { it to entry.source }
        }

        val services = provided.associate { [implementation, _] ->
            implementation to implementation.implemented(annotation, session)
        }

        provided.filter { [implementation, _] -> services[implementation] !in required }
            .forEach { [implementation, written] ->
                reporter.reportOn(written, RemexErrors.UNDECLARED_DEPENDENCY, implementation)
            }

        required.filter { it !in services.values }.forEach { service ->
            reporter.reportOn(source, RemexErrors.MISSING_DEPENDENCY, service)
        }

        reportConflicts(services, source)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkEnvironment(
        declaration: FirRegularClass,
        environment: ClassId,
        implementation: ClassId,
        builtins: List<ClassId>,
        session: FirSession
    ) {
        val call = declaration.getAnnotationByClassId(environment, session) ?: return

        val listed = declaration.symbol.annotationClasses(
            annotation = environment,
            argument = Remex.Annotation.ClientEnvironment.services,
            position = 0,
            session = session,
            vararg = true
        )

        val all = builtins + session.withDependencies(listed, implementation)
        reportConflicts(all.associateWith { it.implemented(implementation, session) }, call.source)
    }

    // Two classes implementing the same service.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun reportConflicts(services: Map<ClassId, ClassId?>, source: KtSourceElement?) {
        val byService = services.entries.groupBy({ it.value }, { it.key })

        byService.forEach { [service, implementations] ->
            if (service != null && implementations.size > 1) {
                reporter.reportOn(
                    source,
                    RemexErrors.CONFLICTING_IMPLEMENTATIONS,
                    service,
                    implementations[0],
                    implementations[1]
                )
            }
        }
    }

    // The service a client or server service implements.
    private fun ClassId.implemented(annotation: ClassId, session: FirSession): ClassId? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) ?: return null

        return symbol.annotationClasses(
            annotation = annotation,
            argument = Remex.Annotation.ClientService.service,
            position = 0,
            session = session
        ).singleOrNull()
    }
}
