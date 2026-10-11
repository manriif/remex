package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.iteration.Loop

internal sealed interface EnumerableInternal<T> : Enumerable<T> {

    fun <R> loop(
        block: Block<R>,
        body: (BlockScope<R>.(loop: Loop, value: T) -> Unit)
    )
}