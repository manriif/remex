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

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirVariableAssignmentChecker
import org.jetbrains.kotlin.fir.expressions.FirDesugaredAssignmentValueReferenceExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirVariableAssignment
import org.jetbrains.kotlin.fir.references.toResolvedPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.types.resolvedType
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * Setting a program value is a statement, which a block writes. The scope of the branches of a
 * When holds expressions only, like Kotlin's when, so a value set there would be set when the
 * program tests the next branch. A program variable takes the scope of its block, and a property
 * of a service the scope it is given.
 */
internal object ExpressionAssignmentChecker : FirVariableAssignmentChecker(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirVariableAssignment) {
        val session = context.session

        // A compound assignment, like count += x, sets what its desugared reference names.
        val target = (expression.lValue as? FirDesugaredAssignmentValueReferenceExpression)
            ?.expressionRef
            ?.value
            ?: expression.lValue

        val access = target as? FirQualifiedAccessExpression ?: return
        val property = access.calleeReference.toResolvedPropertySymbol() ?: return

        val given = access.contextArguments
            .map { it.resolvedType }
            .firstOrNull { it.isA(Remex.Client.ExpressionScope.classId, session) }

        val scope = given ?: if (property.isLocal && property.hasDelegate) {
            val block = context.containingDeclarations.lastOrNull { it.buildsBlock(session) }
            (block as? FirCallableSymbol<*>)?.resolvedReceiverType ?: return
        } else {
            return
        }

        if (scope.isA(Remex.Client.BlockScope.classId, session)) {
            return
        }

        // A compound assignment, like count += x, is desugared on a fake element, which no
        // diagnostic shows on, so the error goes on the value it sets.
        val source = expression.source.takeIf { it?.kind !is KtFakeSourceElementKind }
        reporter.reportOn(source ?: access.source, RemexErrors.ASSIGNMENT_IN_EXPRESSION)
    }
}
