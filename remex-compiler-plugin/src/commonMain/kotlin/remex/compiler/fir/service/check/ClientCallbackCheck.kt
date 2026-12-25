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
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.KotlinBuiltins
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.service.SignatureType
import remex.compiler.fir.service.ancestorMapper
import remex.compiler.fir.service.automaticMapper
import remex.compiler.fir.service.isModel
import remex.compiler.fir.service.mapsInCallbacks

/**
 * A callback of the client, which the server calls back while the function runs. A suspend one
 * waits for the client like a suspend function does, so its function is suspend too. One that is
 * not suspend blocks its caller until the client answers, so its function is not suspend either,
 * and a @Blocking implementation calls it. It takes builtins, models, the values of the
 * composites that the client maps without the service and those of a type parameter of its
 * function, and gives one or nothing. A nullable one defaults to null only, a default callback
 * would be code of the server.
 */
internal object ClientCallbackCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description

        // A builtin, a model, or a value of a composite that the client maps as the service does,
        // like an enum, which the twin carries. It crosses to the client or comes from it, so it
        // holds no stream, no callback and no server handle. A value of a type parameter crosses
        // with the adapter of its type argument.
        fun crosses(type: SignatureType): Boolean {
            if (type.parameter != null) {
                return true
            }

            val classId = type.classId
            val wire = type.wire(description.resources, description.handles)
            val plain = type.arguments.isEmpty()
            val composites = description.composites

            val mapper = composites[classId]
                ?: session.ancestorMapper(classId, composites)
                ?: session.automaticMapper(classId)

            val mapped = plain && session.mapsInCallbacks(classId, mapper)
            val known = classId in KotlinBuiltins || plain && session.isModel(classId) || mapped

            return known && ModelTwin.field(wire, session) is TwinField.Mapped &&
                    Crossing.Data.refuses(wire, session) == null
        }

        description.functions.forEach { function ->
            val signature = function.signature
            val callbacks = signature.parameters.filter { it.first in signature.callbacks }

            callbacks.forEach { [name, type] ->
                val values = type.arguments.dropLast(1).all(::crosses)
                val result = type.arguments.lastOrNull()
                val unit = result == null || result.classId == StandardClassIds.Unit
                val gives = unit || crosses(result)
                val defaulted = name in signature.defaulted && name !in signature.nullDefaulted

                val problem = when {
                    !type.isLambda -> "takes a callback that is not a function"
                    defaulted -> "defaults a callback to something else than null"

                    type.isSuspendLambda != function.suspend ->
                        "takes a callback, which is suspend exactly when its function is"

                    !values -> "takes a callback of a value that is not a builtin, a model, " +
                        "a composite that the client maps without the service, like an enum, " +
                        "or a type parameter"

                    !gives -> "takes a callback whose result is not a builtin, a model, a " +
                        "composite that the client maps without the service, like an enum, or " +
                        "a type parameter"

                    else -> null
                }

                if (problem != null) {
                    reporter.reportOn(
                        service.sourceOf(function.source, function.marker),
                        RemexErrors.UNSUPPORTED_CALLBACK,
                        function.displayName,
                        problem
                    )
                }
            }
        }
    }
}
