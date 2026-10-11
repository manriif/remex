package shuttle.client.compiler.expression

import shuttle.client.compiler.block.Block

internal interface ExpressionInternal<R, T> : Expression<T> {

    fun handleBranches(handle: (Block<R>, T) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <T> Expression<T>.impl: ExpressionInternal<*, T>
            get() = when (this) {
                is ExpressionInternal<*, T> -> this
            }
    }
}