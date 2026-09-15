package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

internal class WhenImpl(block: Block) : When, ConditionalFlow(block) {

    override fun Evaluation.invoke(body: @BlockDsl (BlockScope.() -> Unit)) {
        applyEntry(this, body)
    }

    override fun Else(body: @BlockDsl (BlockScope.() -> Unit)): Expression<Unit> = notClosed {
        applyElse(body)
    }
}