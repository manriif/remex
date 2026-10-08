package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.literal.LiteralScope
import shuttle.client.compiler.literal.LiteralScopeImpl

internal class WhenScopeImpl<T>(block: Block) :
    WhenScope<T>,
    LiteralScope by LiteralScopeImpl,
    SelectionFlow<T>(block) {

    override fun BooleanReference.invoke(body: @BlockDsl (BlockScope.() -> T)) = notClosed {
        applyBranch(this, body)
    }
}