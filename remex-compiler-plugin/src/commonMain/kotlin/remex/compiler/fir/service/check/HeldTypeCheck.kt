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
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.KotlinCollections
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.HeldType
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.ServiceType
import remex.compiler.fir.service.ancestorMapper
import remex.compiler.fir.service.isAutomaticMapper
import remex.compiler.fir.service.isEnumWithoutEntries

/**
 * What the inputs and outputs of the functions hold, at any depth. A stream of an input is
 * collected or emitted to, which suspends, and a collection comes whole, so its elements hold no
 * stream. A result holds nothing that only an input gives, and a flow is the result itself. The
 * composites, resources and handles a function holds are declared by the service or by its
 * dependencies.
 */
internal object HeldTypeCheck : ServiceCheck {

    private val Collected = KotlinCollections + StandardClassIds.Map


    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description

        description.functions.forEach { function ->
            val input = function.inputTypes(session)
            val held = input + function.outputTypes(session)
            val source = service.sourceOf(function.source, function.marker)
            val name = function.displayName

            val streams = input.filter { it.classId in Kotlinx.Coroutines.Flow.streams }
            val nested = streams.any { stream -> stream.holders.any { it in Collected } }
            val direct = streams.any { stream -> stream.holders.none { it in Collected } }

            if (direct && !function.suspend) {
                reporter.reportOn(source, RemexErrors.STREAM_INPUT_NOT_SUSPEND, name)
            }

            if (nested) {
                reporter.reportOn(source, RemexErrors.NESTED_STREAM_INPUT, name)
            }

            // The flow check sees to a result that is itself a flow.
            val given = function.outputTypes(session).filterNot { type ->
                type.holders.isEmpty() && type.classId == Kotlinx.Coroutines.Flow.flow
            }

            Crossing.FunctionResult.refuses(given)?.let { refused ->
                reporter.reportOn(
                    source,
                    RemexErrors.UNSUPPORTED_RESULT,
                    name,
                    refused.text,
                    refused.reason
                )
            }

            undeclaredComposites(held, description.composites, session).forEach { [type, mapper] ->
                reporter.reportOn(source, RemexErrors.UNDECLARED_COMPOSITE, name, type, mapper)
            }

            held.markers(Remex.Handle.resourceHandle).filter { it !in description.resources }
                .forEach { reporter.reportOn(source, RemexErrors.UNDECLARED_RESOURCE, name, it) }

            held.markers(Remex.Handle.serverHandle).filter { it !in description.handles }
                .forEach { reporter.reportOn(source, RemexErrors.UNDECLARED_HANDLE, name, it) }

            // An enum crosses as a composite, alone or as a field.
            val alone = listOf(function.input, function.output)
                .filterIsInstance<ServiceType.Composite>()
                .map { it.type }

            (held.map { it.classId } + alone).distinct().filter(session::isEnumWithoutEntries)
                .forEach { reporter.reportOn(source, RemexErrors.ENUM_WITHOUT_ENTRIES, name, it) }
        }
    }

    // The twins of a model carry the mapper of each composite field, found in their module.
    // The server maps a composite only with the service's own composites and its dependencies'.
    // An enum or a sealed hierarchy of objects no composite maps needs no declaration, nor does a
    // subtype of a declared composite.
    private fun undeclaredComposites(
        held: List<HeldType>,
        composites: Map<ClassId, ClassId>,
        session: FirSession
    ): List<Pair<ClassId, ClassId>> {
        val mapped = held.flatMap { it.classId.twinComposites(session) }.distinct()

        return mapped.filter { [type, mapper] ->
            val declared = composites[type] ?: session.ancestorMapper(type, composites)
            !mapper.isAutomaticMapper && declared != mapper
        }
    }

    // The composites the twin of a model maps, with their mapper. A class without a twin, like a
    // builtin or a composite, maps nothing.
    private fun ClassId.twinComposites(session: FirSession): List<Pair<ClassId, ClassId>> {
        val twinId = createNestedClassId(Remex.Adapter.referenceName)

        val twin = session.symbolProvider.getClassLikeSymbolByClassId(twinId) as? FirClassSymbol<*>
            ?: return emptyList()

        return twin.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .flatMap { it.resolvedReturnType.composites() }
    }

    // CompositeReference<Type, Mapper> in a twin field type, its type arguments included.
    private fun ConeKotlinType.composites(): List<Pair<ClassId, ClassId>> {
        val arguments = (this as? ConeClassLikeType)?.typeArguments.orEmpty()
            .mapNotNull { it.type }

        if (classId == Remex.Reference.composite) {
            val [type, mapper] = arguments.map { it.classId }
            return listOfNotNull(type?.let { mapper?.let { type to mapper } })
        }

        return arguments.flatMap { it.composites() }
    }

    // The markers of the handles of a kind, like Connection for ResourceHandle<Connection>.
    private fun List<HeldType>.markers(handle: ClassId): List<ClassId> =
        filter { it.classId == handle }
            .flatMap { held -> held.type.typeArguments.mapNotNull { it.type?.classId } }
            .distinct()
}
