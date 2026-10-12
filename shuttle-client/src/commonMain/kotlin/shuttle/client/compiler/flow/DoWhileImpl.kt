package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.dsl.flow.DoWhile
import shuttle.client.dsl.flow.LoopControl

internal class DoWhileImpl<R>(
    block: Block<R>,
    body: BlockScope<R>.(LoopControl) -> Unit
) : DoWhile,
    IterationFlow<R>(block) {

    init {
        applyBody(body)
    }

    override fun While(condition: BooleanReference) = applyCondition {
        condition.operand.emit(block)
        block.addInstruction(JumpPendingInstruction.IfTrue(bodyMarker))
    }
}