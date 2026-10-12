package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.range.Enumerable
import shuttle.client.dsl.range.EnumerableInternal
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.dsl.flow.LoopControl

internal fun <R> whileLoop(
    block: Block<R>,
    condition: BooleanReference,
    body: BlockScope<R>.(LoopControl) -> Unit
) = IterationFlow(block).run {
    applyCondition {
        condition.operand.emit(block)
        block.addInstruction(JumpPendingInstruction.IfTrue(bodyMarker))
        block.addInstruction(JumpPendingInstruction.To(endMarker))
    }

    applyBody { loop ->
        body(loop)
        block.addInstruction(JumpPendingInstruction.To(conditionMarker))
    }
}

internal fun <R, T> forLoop(
    block: Block<R>,
    enumerable: Enumerable<T>,
    body: (BlockScope<R>.(control: LoopControl, value: T) -> Unit)
) = when (enumerable) {
    is EnumerableInternal -> enumerable.loop(block, body)
}