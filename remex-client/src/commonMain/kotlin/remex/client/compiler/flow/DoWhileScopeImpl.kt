package remex.client.compiler.flow

import remex.client.dsl.BlockScope
import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.flow.DoWhileScope
import remex.client.dsl.reference.Condition
import remex.utils.closeable.UnsafeCloseableScope

internal class DoWhileScopeImpl<R>(scope: BlockScope<R>) :
    DoWhileScope<R>,
    BlockScope<R> by scope,
    UnsafeCloseableScope() {

    override fun While(condition: Condition): DoWhileCondition = notClosed {
        DoWhileConditionImpl(condition)
    }
}