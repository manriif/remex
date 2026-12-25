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
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.service.SignatureType

/**
 * A lambda is a trailing parameter of a function, like a Kotlin trailing lambda. The server calls
 * it while the function runs, so it takes values the function could return, at most 22, and gives
 * a result the function could take. Its receiver is a marker, which programs get as a context.
 * Only programs pass lambdas.
 */
internal object LambdaCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val description = service.description
        val markers = description.resources + description.handles

        // A value crosses like an output of the function, a value of a type parameter too.
        fun crosses(type: SignatureType): Boolean {
            val wire = type.wire(description.resources, description.handles)
            val session = service.session

            return type.parameter != null || ModelTwin.field(wire, session) is TwinField.Mapped &&
                    Crossing.FunctionResult.refuses(wire, session) == null
        }

        // A result crosses like an input of the function, nullable or not: a value of a type
        // parameter, a builtin, a model, a resource, a handle, a composite, a collection, or a
        // pair or a triple of such parts. A flow would outlive the call of the lambda.
        fun returns(type: SignatureType): Boolean {
            val classId = type.classId

            val input = ModelTwin.field(
                type.wire(description.resources, description.handles),
                service.session
            ) is TwinField.Mapped

            return when {
                classId == StandardClassIds.Unit || type.parameter != null -> true
                classId in Kotlinx.Coroutines.Flow.streams -> false
                classId in KotlinTuples -> input && type.arguments.all(::returns)
                else -> input
            }
        }

        description.functions.forEach { function ->
            val signature = function.signature
            val lambdas = signature.lambdas.map { it.second }
            val values = lambdas.flatMap { it.arguments.dropLast(1) }
            val results = lambdas.map { it.arguments.last() }

            // A callback of the client is a value, which the next check sees to.
            val passed = signature.values.filter { [name, _] -> name !in signature.callbacks }

            val problem = when {
                passed.any { it.second.holdsLambda } ->
                    "takes a lambda before a value, a lambda comes last like a trailing one"

                lambdas.isEmpty() -> null
                function.flow -> "returns a flow, which runs once it returned, so takes no lambda"
                function.operator -> "is an operator, which takes no lambda"

                signature.lambdas.any { [name, _] ->
                    name in signature.defaulted && name !in signature.nullDefaulted
                } -> "defaults a lambda to something else than null"

                lambdas.any { it.arguments.size > 23 } -> "takes a lambda of more than 22 values"

                lambdas.any { it.extension && it.arguments.first().classId !in markers } ->
                    "takes a lambda whose receiver is not a resource or handle marker"

                (values + results).any { it.holdsLambda } ->
                    "takes a lambda taking or giving another one"

                !values.all(::crosses) -> "takes a lambda of a value no function could return"

                !results.all(::returns) ->
                    "takes a lambda whose result is a flow or a value no function could take"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    RemexErrors.UNSUPPORTED_LAMBDA,
                    function.displayName,
                    problem
                )
            }
        }
    }
}
