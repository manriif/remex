package shuttle.client.dsl.enumerable

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl

internal interface EnumerableInternal<out T> : Enumerable<T> {

    fun <R> loop(
        block: Block<R>,
        body: (BlockScope<R>.(control: LoopControl, value: T) -> Unit)
    )
}