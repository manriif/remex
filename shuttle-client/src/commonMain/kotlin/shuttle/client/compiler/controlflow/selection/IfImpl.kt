package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference

internal class IfImpl<T>(
    block: Block,
    evaluation: BooleanReference,
    body: BlockScope.() -> T
) : If<T>,
    SelectionFlow<T>(block) {

    init {
        applyBranch(evaluation, body)
    }

    override fun Elif(
        evaluation: BooleanReference,
        body: @BlockDsl (BlockScope.() -> T)
    ): If<T> = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyBranch(evaluation, body)
        this
    }
}