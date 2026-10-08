package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.iteration.Loop

internal sealed interface EnumerableInternal<T> : Enumerable<T> {

    fun loop(
        block: Block,
        body: (BlockScope.(loop: Loop, value: T) -> Unit)
    )
}