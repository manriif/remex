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
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirEqualityOperatorCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirEqualityOperatorCall
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.isNullLiteral
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.fir.RemexErrors

// A reference stands for a value of the running program, so Kotlin's equality compares the
// references while the program is built, never their values. Equals and IsNull compare them
// inside the program.

/**
 * reference == other, !=, === and !==, and the branches of a when on a reference. A reference of
 * a nullable Kotlin type may be compared with null, which checks the Kotlin value.
 */
internal object ReferenceEqualityChecker : FirEqualityOperatorCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirEqualityOperatorCall) {
        val [left, right] = expression.arguments
        val reference = listOf(left, right).firstOrNull { it.isReference() } ?: return
        val other = if (reference === left) right else left

        if (other.isNullLiteral && reference.resolvedType.isMarkedNullable) {
            return
        }

        reporter.reportOn(expression.source, RemexErrors.REFERENCE_EQUALITY)
    }
}

/**
 * reference.equals(other), and other.equals(reference).
 */
internal object ReferenceEqualsChecker : FirFunctionCallChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val name = expression.calleeReference.name

        if (name != OperatorNameConventions.EQUALS || expression.arguments.size != 1) {
            return
        }

        val receiver = expression.dispatchReceiver ?: expression.extensionReceiver

        if ((listOfNotNull(receiver) + expression.arguments).any { it.isReference() }) {
            reporter.reportOn(expression.source, RemexErrors.REFERENCE_EQUALITY)
        }
    }
}
