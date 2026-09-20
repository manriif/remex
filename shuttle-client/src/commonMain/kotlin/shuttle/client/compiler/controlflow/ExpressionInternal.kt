package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block

internal interface ExpressionInternal<T> : Expression<T> {

    fun apply(block: Block)
}