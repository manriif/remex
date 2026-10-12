package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.flow.If

internal class IfImpl<R, T>(
    block: Block<R>,
    condition: BooleanReference,
    body: BlockScope<R>.() -> T
) : If<R, T>,
    ConditionalFlow<R, T>(block) {

    init {
        applyBranch(condition, body)
    }

    override fun ElseIf(
        condition: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ): If<R, T> = notClosed {
        check(!isElseSet) {
            "Elif block cannot be set after else block"
        }

        applyBranch(condition, body)
        this
    }
}