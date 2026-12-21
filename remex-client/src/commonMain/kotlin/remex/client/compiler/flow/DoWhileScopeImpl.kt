package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.block.BlockScopeImpl
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.flow.DoWhileScope
import remex.client.dsl.reference.Condition

internal class DoWhileScopeImpl<R : Any>(block: Block<R>, around: ExpressionScopeImpl<R>) :
    BlockScopeImpl<R>(block, around),
    DoWhileScope<R> {

    override fun While(condition: Condition): DoWhileCondition = While { condition }

    override fun While(condition: BlockScope<R>.() -> Condition): DoWhileCondition = notClosed {
        DoWhileConditionImpl(condition)
    }
}
