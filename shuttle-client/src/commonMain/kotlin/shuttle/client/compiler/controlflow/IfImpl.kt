package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

internal class IfImpl(
    block: Block,
    evaluation: Evaluation,
    body: BlockScope.() -> Unit
) : If,
    ConditionalFlow(block) {

    init {
        applyEntry(evaluation, body)
    }

    override fun Elif(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> Unit)
    ): If = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyEntry(evaluation, body)
        this
    }

    override fun Else(body: @BlockDsl (BlockScope.() -> Unit)): Expression<Unit> = notClosed {
        applyElse(body)
    }
}