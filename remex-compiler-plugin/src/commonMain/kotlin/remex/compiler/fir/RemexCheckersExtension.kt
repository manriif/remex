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
package remex.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirPropertyChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirEqualityOperatorCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirStringConcatenationCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirThisReceiverExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirVariableAssignmentChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import remex.compiler.fir.adapter.AdapterChecker
import remex.compiler.fir.program.AdapterArgumentChecker
import remex.compiler.fir.program.ExhaustiveWhenChecker
import remex.compiler.fir.program.ExpressionAssignmentChecker
import remex.compiler.fir.program.OuterScopeChecker
import remex.compiler.fir.program.ProgramTypeChecker
import remex.compiler.fir.program.ReevaluatedReferenceChecker
import remex.compiler.fir.program.ReferenceEqualityChecker
import remex.compiler.fir.program.ReferenceEqualsChecker
import remex.compiler.fir.program.ReferenceTemplateChecker
import remex.compiler.fir.program.ReferenceToStringChecker
import remex.compiler.fir.program.SuspendingCallChecker
import remex.compiler.fir.program.TaskCrossingChecker
import remex.compiler.fir.program.ValueKindChecker
import remex.compiler.fir.service.check.BindingChecker
import remex.compiler.fir.service.check.BlockingChecker
import remex.compiler.fir.service.check.DependencyChecker
import remex.compiler.fir.service.check.ServiceChecker
import remex.compiler.fir.service.check.ServiceFaultsChecker
import remex.compiler.fir.service.check.WaitingCallbackChecker

internal class RemexCheckersExtension(session: FirSession) :
    FirAdditionalCheckersExtension(session) {

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> = setOf(
            AdapterChecker,
            ServiceChecker,
            ServiceFaultsChecker,
            DependencyChecker,
            BindingChecker,
            BlockingChecker,
            WaitingCallbackChecker
        )

        override val propertyCheckers: Set<FirPropertyChecker> = setOf(
            ReevaluatedReferenceChecker
        )
    }

    override val expressionCheckers: ExpressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(
            ReferenceToStringChecker,
            ReferenceEqualsChecker,
            SuspendingCallChecker,
            ValueKindChecker,
            ProgramTypeChecker,
            AdapterArgumentChecker,
            ExhaustiveWhenChecker
        )

        override val stringConcatenationCallCheckers: Set<FirStringConcatenationCallChecker> =
            setOf(ReferenceTemplateChecker)

        override val equalityOperatorCallCheckers: Set<FirEqualityOperatorCallChecker> =
            setOf(ReferenceEqualityChecker)

        override val thisReceiverExpressionCheckers: Set<FirThisReceiverExpressionChecker> =
            setOf(OuterScopeChecker)

        override val variableAssignmentCheckers: Set<FirVariableAssignmentChecker> =
            setOf(ExpressionAssignmentChecker)

        override val propertyAccessExpressionCheckers: Set<FirPropertyAccessExpressionChecker> =
            setOf(TaskCrossingChecker)
    }
}
