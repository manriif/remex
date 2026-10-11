package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.instruction.JumpInstructionResolver

internal class DoImpl<R>(
    block: Block<R>,
    body: BlockScope<R>.(Loop) -> Unit
) : Do,
    IterationFlow<R>(block) {

    init {
        applyBody(body)
    }

    override fun While(evaluation: BooleanReference) = applyEvaluation {
        evaluation.source.push(block)
        block.addInstruction(JumpInstructionResolver.IfTrue(bodyMarker))
    }
}