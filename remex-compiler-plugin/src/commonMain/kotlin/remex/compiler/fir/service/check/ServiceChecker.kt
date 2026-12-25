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
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind.Common
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.fir.HeldType
import remex.compiler.fir.classIdIn
import remex.compiler.fir.declaringFile
import remex.compiler.fir.heldTypes
import remex.compiler.fir.service.ServiceArguments
import remex.compiler.fir.service.ServiceDescription
import remex.compiler.fir.service.ServiceFunction
import remex.compiler.fir.service.ServiceType
import remex.compiler.fir.service.ServiceValue
import remex.compiler.fir.service.SignatureFunction
import remex.compiler.fir.service.annotationEntries
import remex.compiler.fir.service.serviceDescription
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

/**
 * Checks a service and the members of its markers, one concern per check.
 */
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val Checks = listOf(
        FaultListCheck,
        CompositeCheck,
        MarkerCheck,
        DeclarationCheck,
        DefaultCheck,
        OperatorCheck,
        FlowCheck,
        LambdaCheck,
        ClientCallbackCheck,
        InlineCheck,
        HiddenModelCheck,
        HeldTypeCheck
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = declaration.getAnnotationByClassId(ServiceAnnotation.classId, session)
            ?: return

        val description = declaration.symbol.serviceDescription(session) ?: return
        val service = CheckedService(declaration, description, annotation, session)

        Checks.forEach { it.check(service) }
    }
}

/**
 * A check of one concern of a service.
 */
internal interface ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    fun check(service: CheckedService)
}

/**
 * A service being checked, with its description and its annotation.
 */
internal class CheckedService(
    val declaration: FirRegularClass,
    val description: ServiceDescription,
    val annotation: FirAnnotation,
    val session: FirSession
) {

    val file: FirFile? = declaration.symbol.declaringFile()

    /**
     * Where a diagnostic about a declaration goes: on it when the file of the service holds it,
     * on the service annotation otherwise, since a checker reports into the file it checks. A
     * member of a marker is written in the file of its marker.
     */
    fun sourceOf(source: KtSourceElement?, marker: ClassId? = null): KtSourceElement? {
        val symbol = marker?.let { session.symbolProvider.getClassLikeSymbolByClassId(it) }
        val local = marker == null || symbol?.declaringFile() == file

        return source?.takeIf { local } ?: annotation.source
    }

    /**
     * The expressions of an array argument of the service annotation, as written.
     */
    fun entries(argument: Name, position: Int): List<FirExpression> =
        declaration.symbol.annotationEntries(ServiceAnnotation.classId, argument, position, session)

    /**
     * Each class an array argument of the service annotation lists, where it is written.
     */
    fun classEntries(argument: Name, position: Int): List<Pair<ClassId, KtSourceElement?>> =
        entries(argument, position).mapNotNull { entry ->
            entry.classIdIn(file)?.let { it to entry.source }
        }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

/**
 * How a diagnostic names a function, after the class of its receiver like Connection.execute.
 */
internal fun functionName(receiver: ClassId?, name: Name): String =
    receiver?.let { "${it.relativeClassName}.$name" } ?: name.asString()

internal val ServiceFunction.displayName: String
    get() = functionName(receiver, name)

internal val SignatureFunction.displayName: String
    get() = functionName(receiver?.classId, name)

/**
 * The types that the input of a function holds, at any depth, and those of its output. A plain
 * one that is no model holds nothing more.
 */
internal fun ServiceFunction.inputTypes(session: FirSession): List<HeldType> =
    inputFields.flatMap { it.heldTypes(session) }

internal fun ServiceFunction.outputTypes(session: FirSession): List<HeldType> =
    when (val output = output) {
        is ServiceValue -> output.type.heldTypes(session)
        is ServiceType.Model -> output.model.constructClassLikeType().heldTypes(session)
        is ServiceType -> emptyList()
    }

/**
 * The wire types of the arguments of a function, in order: those of its arguments, or its one
 * plain model. None for any other plain input, which holds nothing more.
 */
internal val ServiceFunction.inputFields: List<ConeClassLikeType>
    get() = when (val input = input) {
        is ServiceArguments -> input.fields.map { it.second }
        is ServiceType.Model -> listOf(input.model.constructClassLikeType())
        is ServiceType -> emptyList()
    }
