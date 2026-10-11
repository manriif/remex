package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference

internal class IfImpl<R, T>(
    block: Block<R>,
    evaluation: BooleanReference,
    body: BlockScope<R>.() -> T
) : If<R, T>,
    SelectionFlow<R, T>(block) {

    init {
        applyBranch(evaluation, body)
    }

    override fun Elif(
        evaluation: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ): If<R, T> = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyBranch(evaluation, body)
        this
    }
}