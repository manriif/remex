package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.enumeration.EnumerableInternal
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.instruction.JumpInstructionResolver

internal fun <R> whileLoop(
    block: Block<R>,
    evaluation: BooleanReference,
    body: BlockScope<R>.(Loop) -> Unit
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

internal fun <R, T> forLoop(
    block: Block<R>,
    enumerable: Enumerable<T>,
    body: (BlockScope<R>.(loop: Loop, value: T) -> Unit)
) = when (enumerable) {
    is EnumerableInternal -> enumerable.loop(block, body)
}