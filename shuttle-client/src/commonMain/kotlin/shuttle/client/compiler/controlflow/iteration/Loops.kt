package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.enumeration.EnumerableInternal
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.instruction.JumpInstructionResolver

internal fun whileLoop(
    block: Block,
    evaluation: BooleanReference,
    body: BlockScope.(Loop) -> Unit
) = IterationFlow(block).run {
    applyEvaluation {
        evaluation.source.push(block)
        block.addInstruction(JumpInstructionResolver.IfTrue(bodyMarker))
        block.addInstruction(JumpInstructionResolver.To(endMarker))
    }

    applyBody { loop ->
        body(loop)
        block.addInstruction(JumpInstructionResolver.To(evaluationMarker))
    }
}

internal fun <T> forLoop(
    block: Block,
    enumerable: Enumerable<T>,
    body: (BlockScope.(loop: Loop, value: T) -> Unit)
) = when (enumerable) {
    is EnumerableInternal -> enumerable.loop(block, body)
}