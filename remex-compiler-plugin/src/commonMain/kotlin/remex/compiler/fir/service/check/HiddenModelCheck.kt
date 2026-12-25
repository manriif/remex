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
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.Twin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.service.ClientServiceNames
import remex.compiler.fir.service.ServiceDescription
import remex.compiler.fir.service.serviceDescription

/**
 * A top-level program function hides a model of the same name, which programs build through its
 * companion invoke: the explicitly imported function wins where a call fits both, so where the
 * function takes what the model holds. The models it is likely called beside are those the
 * service and its dependencies reach through their signatures, nested ones included, whatever
 * their package, and those of the service's package.
 */
internal object HiddenModelCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description
        val reached = description.reachedModels(session)
        val packageName = service.declaration.symbol.classId.packageFqName

        fun models(name: Name): List<ClassId> {
            val program = ClientServiceNames.program(name)
            return reached.filter { it.shortClassName == program } + ClassId(packageName, program)
        }

        // A function is called with the references of its parameters, the defaulted ones left
        // out or not.
        description.functions
            .filter { !it.operator && it.kind == Regular }
            .forEach { function ->
                val signature = function.signature

                val taken = signature.parameters.map { [name, type] ->
                    val wire = type.wire(description.resources, description.handles)
                    val reference = (ModelTwin.field(wire, session) as? TwinField.Mapped)?.type

                    Taken(reference, defaulted = name in signature.defaulted)
                }

                val hidden = models(function.name).firstOrNull { it.fits(taken, session) }
                    ?: return@forEach

                val source = service.sourceOf(function.source, function.marker)
                val name = function.name.asString()

                reporter.reportOn(source, RemexErrors.HIDDEN_MODEL, name, hidden)
            }

        // An inline function takes references of its own, so its name alone tells.
        description.inlines.filter { !it.extension }.forEach { inline ->
            val hidden = models(inline.name).firstOrNull { it.isConstructible(session) }
                ?: return@forEach

            val source = service.sourceOf(inline.source)
            reporter.reportOn(source, RemexErrors.HIDDEN_MODEL, inline.name.asString(), hidden)
        }
    }

    // The classes the signatures of a service and of its dependencies reach, nested ones
    // included. An inline function holds no model, its types have references.
    private fun ServiceDescription.reachedModels(session: FirSession): Set<ClassId> {
        val dependencies = dependencies.mapNotNull { dependency ->
            session.symbolProvider.getClassLikeSymbolByClassId(dependency)
                ?.serviceDescription(session)
        }

        val functions = (dependencies + this).flatMap { it.functions }
        val held = functions.flatMap { it.inputTypes(session) + it.outputTypes(session) }

        return held.mapTo(mutableSetOf()) { it.classId }
    }

    // A model with a twin that programs build.
    private fun ClassId.isConstructible(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) ?: return false
        return Twin.All.any { it.isConstructible && symbol.hasAnnotation(it.annotation, session) }
    }

    // A parameter of a function as a program gives it: its reference, null when it has none, and
    // whether a call may leave it out.
    private class Taken(val reference: ConeKotlinType?, val defaulted: Boolean)

    // Whether a call that builds the model also fits the function: the function takes the
    // references of the fields of the model in order, an optional one aside, and its other
    // parameters have a default. A generic model is built through its Reference, which no
    // function hides.
    private fun ClassId.fits(taken: List<Taken>, session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
            as? FirRegularClassSymbol ?: return false

        if (!isConstructible(session) || symbol.typeParameterSymbols.isNotEmpty()) {
            return false
        }

        val held = ModelTwin.fields(symbol, session).values.toList()

        if (held.size > taken.size || !taken.drop(held.size).all { it.defaulted }) {
            return false
        }

        return held.zip(taken).all { [field, parameter] ->
            parameter.reference != null && field.unwrapped() == parameter.reference.unwrapped()
        }
    }

    // The reference that an optional holds, or the reference itself.
    private fun ConeKotlinType.unwrapped(): ConeKotlinType {
        val optional = (this as? ConeClassLikeType)
            ?.takeIf { it.classId == Remex.Reference.optional }

        return optional?.typeArguments?.singleOrNull()?.type?.unwrapped() ?: this
    }
}
