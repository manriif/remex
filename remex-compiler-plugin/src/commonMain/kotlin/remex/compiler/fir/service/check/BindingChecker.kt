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
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.Closeables
import remex.compiler.fir.MarkerKind
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.declaringFile
import remex.compiler.fir.service.annotationEntries
import remex.compiler.fir.service.classPair
import remex.compiler.fir.service.implementedService
import remex.compiler.Remex.Annotation.HandleBinding as HandleBindingAnnotation
import remex.compiler.Remex.Annotation.ResourceBinding as ResourceBindingAnnotation
import remex.compiler.Remex.Annotation.ServerService as ServerServiceAnnotation

/**
 * A server service binds each resource and each handle of its service exactly once.
 * Those of a dependency are bound by the dependency's server service.
 */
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
        checkClosing(resources)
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
                    RemexErrors.DUPLICATE_BINDING,
                    kind,
                    binding.marker
                )
            }
        }

        val bound = bindings.map { it.marker }

        declared.filter { it !in bound }.forEach { marker ->
            reporter.reportOn(source, RemexErrors.MISSING_BINDING, kind, marker)
        }

        bindings.filter { it.marker !in declared }.forEach { binding ->
            reporter.reportOn(binding.source, RemexErrors.UNKNOWN_BINDING, kind, binding.marker)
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
                    RemexErrors.BINDING_INHERITANCE,
                    binding.marker,
                    parent
                )
            }
        }
    }

    // The server closes what it keeps for a resource, in place or by suspending. An annotation
    // argument has a single bound, which cannot name both, so the check is here.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkClosing(resources: List<Binding>) {
        val session = context.session
        val open = resources.filter { it.type.supertypes(session).none(Closeables::contains) }

        open.forEach { reporter.reportOn(it.source, RemexErrors.UNCLOSEABLE_BINDING, it.type) }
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
            val [bound, kept] = entry.classPair(marker, type, file) ?: return@mapNotNull null
            Binding(bound, kept, entry.source)
        }
    }
}
