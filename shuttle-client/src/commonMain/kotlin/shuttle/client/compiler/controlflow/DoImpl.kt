package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationImpl.Companion.impl

internal class DoImpl(
    block: Block,
    body: Loop.() -> Unit
) : Do,
    LoopControlFlow(block) {

    private var isWhileSet = false

    init {
        init(body) {

        }
    }

    override fun While(evaluation: Evaluation) = notClosed {
        check(!isWhileSet) {
            "While condition can only be set once"
        }

        evaluation.impl.handleJumping(block, marker)
        isWhileSet = true
    }
}