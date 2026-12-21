package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.flow.Conditional
import remex.client.dsl.flow.WhenScope
import remex.reference.BooleanReference

internal class WhenScopeImpl<R : Any, T>(block: Block<R>, around: ExpressionScopeImpl<R>) :
    ExpressionScopeImpl<R>(block, around),
    WhenScope<R, T>,
    Conditional<R, T> {

    private val flow = ConditionalFlow<R, T>(block, "When")

    override fun BooleanReference.invoke(body: @BlockDsl (BlockScope<R>.() -> T)) = notClosed {
        flow.applyBranch(this, body)
    }

    override fun Else(body: BlockScope<R>.() -> T): Expression<T> = flow.Else(body)
}
