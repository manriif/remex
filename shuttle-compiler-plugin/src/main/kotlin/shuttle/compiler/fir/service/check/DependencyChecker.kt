package shuttle.compiler.fir.service.check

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
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.classIdIn
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.service.annotationClasses
import shuttle.compiler.fir.service.annotationEntries
import shuttle.compiler.fir.service.implementedService
import shuttle.compiler.fir.service.withDependencies

// A client or server service names one implementation per service its service depends on.
// An environment gets each service from one class only, the listed ones and their dependencies.
internal object DependencyChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Implementations = listOf(
        Shuttle.Annotation.ClientService.classId,
        Shuttle.Annotation.ServerService.classId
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
            environment = Shuttle.Annotation.ClientEnvironment.classId,
            implementation = Shuttle.Annotation.ClientService.classId,
            builtins = Shuttle.Client.Service.builtinClientServices,
            session = session
        )

        checkEnvironment(
            declaration = declaration,
            environment = Shuttle.Annotation.ServerEnvironment.classId,
            implementation = Shuttle.Annotation.ServerService.classId,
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
            argument = Shuttle.Annotation.ClientService.dependencies,
            position = 1,
            session = session
        )

        // Each implementation listed, where it is written.
        val provided = entries.mapNotNull { entry ->
            entry.classIdIn(file)?.let { it to entry.source }
        }

        val services = provided.associate { (implementation, _) ->
            implementation to implementation.implemented(annotation, session)
        }

        provided.filter { (implementation, _) -> services[implementation] !in required }
            .forEach { (implementation, written) ->
                reporter.reportOn(written, ShuttleErrors.UNDECLARED_DEPENDENCY, implementation)
            }

        required.filter { it !in services.values }.forEach { service ->
            reporter.reportOn(source, ShuttleErrors.MISSING_DEPENDENCY, service)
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
            argument = Shuttle.Annotation.ClientEnvironment.services,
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

        byService.forEach { (service, implementations) ->
            if (service != null && implementations.size > 1) {
                reporter.reportOn(
                    source,
                    ShuttleErrors.CONFLICTING_IMPLEMENTATIONS,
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
            argument = Shuttle.Annotation.ClientService.service,
            position = 0,
            session = session
        ).singleOrNull()
    }
}
