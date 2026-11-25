package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.LiteralScope
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.dsl.flow.WhenScope
import remex.reference.BooleanReference

internal class WhenScopeImpl<R, T>(block: Block<R>) :
    WhenScope<R, T>,
    LiteralScope by LiteralScopeImpl,
    ConditionalFlow<R, T>(block) {

    override fun BooleanReference.invoke(body: @BlockDsl (BlockScope<R>.() -> T)) = notClosed {
        applyBranch(this, body)
    }
}