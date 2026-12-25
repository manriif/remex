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
package remex.compiler.fir.program

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirStringConcatenationCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirStringConcatenationCall
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.types.isAnyOrNullableAny
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.fir.types.varargElementType
import org.jetbrains.kotlin.fir.unwrapSubstitutionOverrides
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

// A reference stands for a value of the running program, so it has no Kotlin text while the
// program is built. ToString() gives its text inside the program.

/**
 * reference.toString(), and a reference passed where a function outside Remex takes Any, which
 * turns it into text, like "text" + reference, println(reference) or append(reference).
 */
internal object ReferenceToStringChecker : FirFunctionCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val name = expression.calleeReference.name

        if (name == OperatorNameConventions.TO_STRING && expression.arguments.isEmpty()) {
            val receiver = expression.dispatchReceiver ?: expression.extensionReceiver

            if (receiver?.isReference() == true) {
                reporter.reportOn(receiver.source, RemexErrors.REFERENCE_TO_STRING)
            }

            return
        }

        // ReferenceEqualsChecker reports a.equals(b).
        if (name == OperatorNameConventions.EQUALS) {
            return
        }

        val callee = expression.calleeReference.toResolvedCallableSymbol()
        val function = callee as? FirFunctionSymbol<*> ?: return

        if (function.callableId.packageName.startsWith(Remex.fqn)) {
            return
        }

        // Any through a type argument, like in MutableList<Any>.add, holds the reference as it is.
        val declared = function.unwrapSubstitutionOverrides().valueParameterSymbols

        expression.resolvedArgumentMapping?.forEach { [argument, parameter] ->
            val index = function.valueParameterSymbols.indexOf(parameter.symbol)
            val symbol = declared.getOrNull(index) ?: parameter.symbol
            val type = symbol.resolvedReturnType

            val element = if (symbol.isVararg) type.varargElementType() else type

            if (!element.lowerBoundIfFlexible().isAnyOrNullableAny) {
                return@forEach
            }

            val values = (argument as? FirVarargArgumentsExpression)?.arguments ?: listOf(argument)

            values.filter { it.isReference() }
                .forEach { reporter.reportOn(it.source, RemexErrors.REFERENCE_TO_STRING) }
        }
    }
}

/**
 * "$reference" and "${reference}".
 */
internal object ReferenceTemplateChecker : FirStringConcatenationCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirStringConcatenationCall) {
        expression.arguments.filter { it.isReference() }
            .forEach { reporter.reportOn(it.source, RemexErrors.REFERENCE_TO_STRING) }
    }
}
