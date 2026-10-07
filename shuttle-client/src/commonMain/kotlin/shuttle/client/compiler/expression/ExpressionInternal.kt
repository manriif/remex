package shuttle.client.compiler.expression

import shuttle.client.compiler.block.Block

internal interface ExpressionInternal<T> : Expression<T> {

    fun handleBranches(handle: (Block, T) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <T> Expression<T>.impl: ExpressionInternal<T>
            get() = when (this) {
                is ExpressionInternal -> this
            }
    }
}