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
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory2
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors

/**
 * A program takes its input from the client and gives it its output. One model fits both, so the
 * adapters given to the program factory tell what crosses: the input holds no server handle, and
 * the output holds nothing that only an input gives. Each is reported on its adapter.
 *
 * An adapter typed by a type parameter is not seen here. The client then refuses the program when
 * it is built.
 */
internal object ProgramTypeChecker : FirFunctionCallChecker(Common) {

    private val Input = Name.identifier("input")
    private val Output = Name.identifier("output")

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val function = expression.calleeReference.toResolvedCallableSymbol() ?: return

        if (function.callableId != Remex.Client.ProgramFactory.creating) {
            return
        }

        val arguments = expression.typeArguments.map { argument ->
            (argument as? FirTypeProjectionWithVariance)?.typeRef?.coneType
        }

        val types = function.typeParameterSymbols.map { it.name }.zip(arguments).toMap()

        check(
            expression = expression,
            type = types[Remex.Client.ProgramFactory.input],
            crossing = ProgramInput,
            adapter = Input,
            error = RemexErrors.UNSUPPORTED_PROGRAM_INPUT
        )

        check(
            expression = expression,
            type = types[Remex.Client.ProgramFactory.output],
            crossing = ProgramOutput,
            adapter = Output,
            error = RemexErrors.UNSUPPORTED_PROGRAM_OUTPUT
        )
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun check(
        expression: FirFunctionCall,
        type: ConeKotlinType?,
        crossing: Crossing,
        adapter: Name,
        error: KtDiagnosticFactory2<String, String>
    ) {
        val refused = type?.let { crossing.refuses(it, context.session) } ?: return

        val argument = expression.resolvedArgumentMapping?.entries
            ?.firstOrNull { it.value.name == adapter }?.key

        val source = argument?.source ?: expression.calleeReference.source
        reporter.reportOn(source, error, refused.text, refused.reason)
    }
}
