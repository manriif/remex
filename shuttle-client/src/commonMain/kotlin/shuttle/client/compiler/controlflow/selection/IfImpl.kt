package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

internal class IfImpl<T>(
    block: Block,
    evaluation: Evaluation,
    body: BlockScope.() -> T
) : If<T>,
    SelectionFlow<T>(block) {

    init {
        applyBranch(evaluation, body)
    }

    override fun Elif(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> T)
    ): If<T> = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyBranch(evaluation, body)
        this
    }
}