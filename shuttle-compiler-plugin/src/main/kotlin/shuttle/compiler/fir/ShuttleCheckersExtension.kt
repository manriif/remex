package shuttle.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirPropertyChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirStringConcatenationCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirThisReceiverExpressionChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import shuttle.compiler.fir.adapter.AdapterChecker
import shuttle.compiler.fir.program.OuterScopeChecker
import shuttle.compiler.fir.program.ReevaluatedReferenceChecker
import shuttle.compiler.fir.program.ReferenceTemplateChecker
import shuttle.compiler.fir.program.ReferenceToStringChecker
import shuttle.compiler.fir.program.SuspendingCallChecker
import shuttle.compiler.fir.program.TaskCrossingChecker
import shuttle.compiler.fir.program.ValueKindChecker
import shuttle.compiler.fir.service.check.BindingChecker
import shuttle.compiler.fir.service.check.BlockingChecker
import shuttle.compiler.fir.service.check.DependencyChecker
import shuttle.compiler.fir.service.check.ServiceChecker
import shuttle.compiler.fir.service.check.ServiceFaultsChecker
import shuttle.compiler.fir.service.check.WaitingCallbackChecker

internal class ShuttleCheckersExtension(session: FirSession) :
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
            SuspendingCallChecker,
            ValueKindChecker
        )

        override val stringConcatenationCallCheckers: Set<FirStringConcatenationCallChecker> =
            setOf(ReferenceTemplateChecker)

        override val thisReceiverExpressionCheckers: Set<FirThisReceiverExpressionChecker> =
            setOf(OuterScopeChecker)

        override val propertyAccessExpressionCheckers: Set<FirPropertyAccessExpressionChecker> =
            setOf(TaskCrossingChecker)
    }
}
