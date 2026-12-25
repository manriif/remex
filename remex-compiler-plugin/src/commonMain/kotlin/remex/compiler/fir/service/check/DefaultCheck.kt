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

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirThisReceiverExpression
import org.jetbrains.kotlin.fir.references.toResolvedSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.isSomeFunctionType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * A default runs on the side leaving its parameter out: the client of a direct call, or the
 * server of a program. Neither holds the service, nor a resource or handle as declared. Functions
 * of the same receiver differing only by nullability would clash on the JVM. The members of the
 * markers that the service lists are checked too, their marker being their receiver, when this
 * module declares them. Those of a dependency are checked with the dependency, and compared here
 * only with the functions of the service.
 */
internal object DefaultCheck : ServiceCheck {

    // A server function, with its receiver and the marker declaring it, if any. It is the
    // service's own, unless the marker is one of a dependency.
    private class Served(
        val function: FirNamedFunction,
        val receiver: ConeKotlinType?,
        val marker: ClassId?,
        val own: Boolean
    ) {

        val types: List<ConeKotlinType>
            get() = listOfNotNull(receiver) +
                    function.valueParameters.map { it.returnTypeRef.coneType }
    }

    @OptIn(DirectDeclarationsAccess::class, SymbolInternals::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val markers = service.description.resources + service.description.handles
        val functions = service.declaration.declarations.filterIsInstance<FirNamedFunction>()

        functions.forEach { function ->
            val receiver = function.receiverParameter
                ?.takeIf { it.typeRef.coneType.holdsMarker(markers) }
                ?.symbol

            checkDefaults(service, function, receiver, marker = null, markers)
        }

        val sourceMarkers = markers
            .mapNotNull { session.symbolProvider.getClassLikeSymbolByClassId(it) }
            .filterIsInstance<FirRegularClassSymbol>()
            .filter { it.origin == FirDeclarationOrigin.Source }
            .distinct()

        val declared = service.description.declaredResources + service.description.declaredHandles

        // A marker member and an extension of the service body on its marker are both server
        // functions taking the marker.
        val members = sourceMarkers.flatMap { marker ->
            val own = marker.classId in declared

            marker.fir.declarations.filterIsInstance<FirNamedFunction>().map { function ->
                if (own) {
                    checkDefaults(service, function, marker, marker.classId, markers)
                }

                Served(function, marker.classId.constructClassLikeType(), marker.classId, own)
            }
        }

        // An inline function has neither, its program functions get JVM names of their own.
        val served = functions
            .filter { !it.hasAnnotation(Remex.Annotation.Inline.classId, session) }
            .map { Served(it, it.receiverParameter?.typeRef?.coneType, marker = null, own = true) }

        checkErasure(service, served + members)
    }

    // A default may read neither the service, nor a receiver holding a marker, nor a parameter
    // holding one.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDefaults(
        service: CheckedService,
        function: FirNamedFunction,
        receiver: FirBasedSymbol<*>?,
        marker: ClassId?,
        markers: List<ClassId>
    ) {
        val written = marker ?: function.receiverParameter?.typeRef?.coneType?.classId
        val name = functionName(written, function.name)

        // A lambda holding a marker defaults to null, which reads nothing.
        val handled = function.valueParameters
            .filter { it.returnTypeRef.coneType.holdsMarker(markers) }
            .filter { !it.returnTypeRef.coneType.isSomeFunctionType(service.session) }
            .map { it.symbol }
            .toSet()

        function.valueParameters.forEach { parameter ->
            val default = parameter.defaultValue ?: return@forEach
            val source = service.sourceOf(parameter.source, marker)

            if (parameter.symbol in handled) {
                reporter.reportOn(source, RemexErrors.DEFAULTED_HANDLE, name, parameter.name)
            }

            if (default.reads(service.declaration.symbol, receiver, handled)) {
                reporter.reportOn(source, RemexErrors.DEFAULT_READS_HANDLE, name, parameter.name)
            }
        }
    }

    // Functions of the same receiver differing only by nullability would clash on the JVM, in
    // the server functions and in the direct calls. A nullable primitive is boxed, so it differs.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkErasure(service: CheckedService, functions: List<Served>) {
        val groups = functions.groupBy { served ->
            val erased = served.types.map { it.erasure(service.session) }
            listOf(served.function.name.asString()) + erased
        }

        // Exact duplicates are reported as server signature clashes. A group without a function
        // of the service is reported with the dependency.
        groups.values.filter { group -> group.any { it.own } }.forEach { erased ->
            erased.distinctBy { it.types }.drop(1).forEach { served ->
                reporter.reportOn(
                    service.sourceOf(served.function.source, served.marker),
                    RemexErrors.NULLABILITY_OVERLOAD,
                    functionName(served.receiver?.classId, served.function.name)
                )
            }
        }
    }

    // The class a type erases to on the JVM, a nullable primitive being boxed.
    private fun ConeKotlinType.erasure(session: FirSession): String {
        val type = fullyExpandedType(session)
        val classId = type.classId ?: return "?"
        val boxed = type.isMarkedNullable && classId in StandardClassIds.primitiveTypes

        return classId.asString() + if (boxed) "?" else ""
    }

    // Whether the expression reads the service, the receiver or one of the parameters.
    private fun FirExpression.reads(
        service: FirBasedSymbol<*>,
        receiver: FirBasedSymbol<*>?,
        parameters: Set<FirBasedSymbol<*>>
    ): Boolean {
        var reads = false

        accept(object : FirVisitorVoid() {

            override fun visitElement(element: FirElement) {
                val symbol = when (element) {
                    is FirThisReceiverExpression -> element.calleeReference.boundSymbol

                    is FirQualifiedAccessExpression ->
                        element.calleeReference.toResolvedSymbol<FirBasedSymbol<*>>()

                    else -> null
                }

                val read = symbol == service || symbol == receiver || symbol in parameters

                if (symbol != null && read) {
                    reads = true
                }

                element.acceptChildren(this)
            }
        })

        return reads
    }

    private fun ConeKotlinType.holdsMarker(markers: List<ClassId>): Boolean {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty().mapNotNull { it.type }
        return classId in markers || arguments.any { it.holdsMarker(markers) }
    }
}
