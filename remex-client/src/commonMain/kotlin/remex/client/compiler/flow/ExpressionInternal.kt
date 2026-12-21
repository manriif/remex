package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.Expression

internal interface ExpressionInternal<R, T> : Expression<T> {

    /**
     * The values of the branches that give one, known before any is stored.
     */
    val values: List<T>

    fun handleBranches(handle: (Block<R>, T) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <T> Expression<T>.impl: ExpressionInternal<*, T>
            get() = when (this) {
                is ExpressionInternal<*, T> -> this

                else -> error(
                    "${this::class.simpleName} is not an expression of the Remex client"
                )
            }
    }
}