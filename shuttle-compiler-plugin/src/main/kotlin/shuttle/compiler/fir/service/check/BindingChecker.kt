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
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.fir.MarkerKind
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.Shuttle.Annotation.HandleBinding as HandleBindingAnnotation
import shuttle.compiler.Shuttle.Annotation.ResourceBinding as ResourceBindingAnnotation
import shuttle.compiler.Shuttle.Annotation.ServerService as ServerServiceAnnotation
import shuttle.compiler.fir.service.annotationEntries
import shuttle.compiler.fir.service.classLiteral
import shuttle.compiler.fir.service.implementedService

// A server service binds each resource and each handle of its service exactly once.
// Those of a dependency are bound by the dependency's server service.
internal object BindingChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = ServerServiceAnnotation.classId
        val source = declaration.getAnnotationByClassId(annotation, session)?.source ?: return
        val service = declaration.symbol.implementedService(session) ?: return

        val resources = declaration.symbol.bindings(
            argument = ServerServiceAnnotation.resources,
            position = 2,
            marker = ResourceBindingAnnotation.resource,
            type = ResourceBindingAnnotation.type,
            session = session
        )

        val handles = declaration.symbol.bindings(
            argument = ServerServiceAnnotation.handles,
            position = 3,
            marker = HandleBindingAnnotation.handle,
            type = HandleBindingAnnotation.type,
            session = session
        )

        checkBindings(MarkerKind.Resource, resources, service.declaredResources, source)
        checkBindings(MarkerKind.Handle, handles, service.declaredHandles, source)
        checkInheritance(resources + handles)
    }

    // Each marker of the service is bound once, and only those are.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkBindings(
        kind: MarkerKind,
        bindings: List<Binding>,
        declared: List<ClassId>,
        source: KtSourceElement
    ) {
        bindings.groupBy { it.marker }.values.forEach { same ->
            same.drop(1).forEach { binding ->
                reporter.reportOn(
                    binding.source,
                    ShuttleErrors.DUPLICATE_BINDING,
                    kind,
                    binding.marker
                )
            }
        }

        val bound = bindings.map { it.marker }

        declared.filter { it !in bound }.forEach { marker ->
            reporter.reportOn(source, ShuttleErrors.MISSING_BINDING, kind, marker)
        }

        bindings.filter { it.marker !in declared }.forEach { binding ->
            reporter.reportOn(binding.source, ShuttleErrors.UNKNOWN_BINDING, kind, binding.marker)
        }
    }

    // A handle of a marker is one of every marker it extends, like a Kotlin subtype. So the type
    // bound to it must extend those bound to them, the server receiving it as any of them.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkInheritance(bindings: List<Binding>) {
        val session = context.session
        val types = bindings.associate { it.marker to it.type }

        bindings.forEach { binding ->
            val markers = binding.marker.supertypes(session).filter { it in types }
            val boundSupertypes = binding.type.supertypes(session)

            markers.filter { types.getValue(it) !in boundSupertypes }.forEach { parent ->
                reporter.reportOn(
                    binding.source,
                    ShuttleErrors.BINDING_INHERITANCE,
                    binding.marker,
                    parent
                )
            }
        }
    }

    // Every class the class extends, itself included.
    private fun ClassId.supertypes(session: FirSession): Set<ClassId> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val parents = symbol?.resolvedSuperTypes.orEmpty().mapNotNull { it.classId }

        return setOf(this) + parents.flatMap { it.supertypes(session) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Bindings
    ///////////////////////////////////////////////////////////////////////////

    // A marker and the type the server keeps for it, as the server service lists them.
    private class Binding(val marker: ClassId, val type: ClassId, val source: KtSourceElement?)

    // The bindings of one argument, in order, duplicates included.
    private fun FirRegularClassSymbol.bindings(
        argument: Name,
        position: Int,
        marker: Name,
        type: Name,
        session: FirSession
    ): List<Binding> {
        val file = declaringFile()
        val annotation = ServerServiceAnnotation.classId

        return annotationEntries(annotation, argument, position, session).mapNotNull { entry ->
            val bound = entry.classLiteral(marker, position = 0, file)
            val kept = entry.classLiteral(type, position = 1, file)

            if (bound == null || kept == null) null else Binding(bound, kept, entry.source)
        }
    }
}
