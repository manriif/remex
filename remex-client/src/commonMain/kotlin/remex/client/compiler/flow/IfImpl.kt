package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.If
import remex.client.dsl.reference.Condition

internal class IfImpl<R, T>(
    block: Block<R>,
    condition: Condition,
    body: BlockScope<R>.() -> T
) : If<R, T>,
    ConditionalFlow<R, T>(block) {

    init {
        applyBranch(condition, body)
    }

    override fun ElseIf(
        condition: Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyBranch(condition, body)
        this
    }
}