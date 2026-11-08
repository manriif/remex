package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.flow.WhenScope
import shuttle.reference.BooleanReference

internal class WhenScopeImpl<R, T>(block: Block<R>) :
    WhenScope<R, T>,
    LiteralScope by LiteralScopeImpl,
    ConditionalFlow<R, T>(block) {

    override fun BooleanReference.invoke(body: @BlockDsl (BlockScope<R>.() -> T)) = notClosed {
        applyBranch(this, body)
    }
}