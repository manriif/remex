package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.literal.LiteralScope
import shuttle.client.compiler.literal.LiteralScopeImpl

internal class WhenScopeImpl<R, T>(block: Block<R>) :
    WhenScope<R, T>,
    LiteralScope by LiteralScopeImpl,
    SelectionFlow<R, T>(block) {

    override fun BooleanReference.invoke(body: @BlockDsl (BlockScope<R>.() -> T)) = notClosed {
        applyBranch(this, body)
    }
}