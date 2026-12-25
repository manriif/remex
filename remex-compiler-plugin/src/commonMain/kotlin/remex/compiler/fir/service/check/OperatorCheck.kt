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
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.ServiceFunction
import remex.compiler.fir.service.ServiceOutput
import remex.compiler.fir.service.ServiceType

/**
 * An operator extension follows the Kotlin operator of its name.
 */
internal object OperatorCheck : ServiceCheck {

    private val UnaryOperators = setOf("unaryPlus", "unaryMinus", "not", "inc", "dec")

    private val BinaryOperators = setOf(
        "plus", "minus", "times", "div", "rem", "compareTo", "contains", "rangeTo", "rangeUntil"
    )

    private val Operators = buildSet {
        addAll(UnaryOperators)
        addAll(BinaryOperators)
        add("get")
        add("set")
        add("invoke")
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        service.description.functions.filter { it.operator }.forEach { function ->
            val name = function.name.asString()
            val arguments = function.arguments

            val problem = when {
                function.kind != Extension -> "must be an extension"
                name !in Operators -> "is not one of ${Operators.joinToString()}"
                name in UnaryOperators && arguments != 0 -> "takes its receiver only"
                name in BinaryOperators && arguments != 1 -> "takes its receiver and one argument"
                name == "get" && arguments < 1 -> "takes its receiver and at least one argument"

                // Programs increment references, which have no subtypes.
                (name == "inc" || name == "dec") && function.output != function.input ->
                    "must return the type of its receiver"

                name == "compareTo" && function.output.builtin != StandardClassIds.Int ->
                    "must return Int"

                name == "contains" && function.output.builtin != StandardClassIds.Boolean ->
                    "must return Boolean"

                else -> null
            }

            if (problem != null) {
                reporter.reportOn(
                    service.sourceOf(function.source, function.marker),
                    RemexErrors.INVALID_OPERATOR,
                    function.displayName,
                    problem
                )
            }
        }
    }

    // The arguments an extension takes after its receiver, which comes first.
    private val ServiceFunction.arguments: Int
        get() = (inputFields.size - 1).coerceAtLeast(0)

    private val ServiceOutput.builtin: ClassId?
        get() = (this as? ServiceType.Builtin)?.value
}
