package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.flow.If
import remex.client.dsl.reference.Condition

internal class IfImpl<R, T>(
    block: Block<R>,
    condition: Condition,
    body: BlockScope<R>.() -> T
) : If<R, T> {

    private val flow = ConditionalFlow<R, T>(block, "If")

    init {
        flow.applyBranch(condition, body)
    }

    override fun ElseIf(
        condition: Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = ElseIf({ condition }, body)

    override fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = flow.notClosed({ closedMessage(flow.name) }) {
        flow.applyBranch(condition, body = body)
        this
    }

    override fun Else(body: BlockScope<R>.() -> T): Expression<T> = flow.Else(body)
}
