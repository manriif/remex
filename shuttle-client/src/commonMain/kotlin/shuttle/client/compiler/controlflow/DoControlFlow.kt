package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluatable

internal class DoControlFlow(
    block: Block,
    body: BlockScope.(Loop) -> Unit
) : Do,
    LoopControlFlow(block) {

    init {
        applyBody(body)
    }

    override fun While(evaluatable: Evaluatable) = applyConditions(evaluatable)
}