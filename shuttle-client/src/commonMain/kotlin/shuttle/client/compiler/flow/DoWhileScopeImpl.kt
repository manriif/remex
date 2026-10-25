package shuttle.client.compiler.flow

import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileConditionImpl
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.reference.Condition
import shuttle.utils.closeable.UnsafeCloseableScope

internal class DoWhileScopeImpl<R>(scope: BlockScope<R>) :
    DoWhileScope<R>,
    BlockScope<R> by scope,
    UnsafeCloseableScope() {

    override fun While(condition: Condition): DoWhileCondition = notClosed {
        DoWhileConditionImpl(condition)
    }
}