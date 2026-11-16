package shuttle.client.compiler.flow

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.Expression

@OptIn(ShuttleGeneratedApi::class)
internal interface ExpressionInternal<R, T> : Expression<T> {

    fun handleBranches(handle: (Block<R>, T) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <T> Expression<T>.impl: ExpressionInternal<*, T>
            get() = when (this) {
                is ExpressionInternal<*, T> -> this

                else -> error(
                    "${this::class.simpleName} is not an expression of the Shuttle client"
                )
            }
    }
}