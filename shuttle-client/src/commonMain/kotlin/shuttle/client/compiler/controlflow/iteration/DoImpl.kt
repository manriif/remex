package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference

internal class DoImpl(
    block: Block,
    body: BlockScope.(Loop) -> Unit
) : Do,
    IterationFlow(block) {

    init {
        applyBody(body)
    }

    override fun While(evaluation: BooleanReference) = applyEvaluation(evaluation)
}