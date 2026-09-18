package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

internal class DoImpl(
    block: Block,
    body: BlockScope.(Loop) -> Unit
) : Do,
    IterationFlow(block) {

    init {
        applyBody(body)
    }

    override fun While(evaluation: Evaluation) = applyConditions(evaluation)
}