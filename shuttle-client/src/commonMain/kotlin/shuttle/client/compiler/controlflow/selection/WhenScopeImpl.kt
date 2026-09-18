package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.literal.LiteralScope

internal class WhenScopeImpl<T>(
    block: Block,
    literalScope: LiteralScope
) : WhenScope<T>,
    LiteralScope by literalScope,
    SelectionFlow<T>(block) {

    override fun Evaluation.invoke(body: @BlockDsl (BlockScope.() -> T)) {
        applyBranch(this, body)
    }
}