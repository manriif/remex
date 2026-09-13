package shuttle.client.compiler.enumerables

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValue

internal sealed interface EnumerableInternal<T> : Enumerable<T>, StackValue {

}

///////////////////////////////////////////////////////////////////////////
// Progression
///////////////////////////////////////////////////////////////////////////

internal interface ProgressionInternal<T> : EnumerableInternal<T>, Enumerable.Progression<T>

internal class ProgressionInternalImpl<T>(
    private val start: StackValue,
    private val endInclusive: StackValue,
    private val step: StackValue
) : ProgressionInternal<T> {

    override fun push(block: Block) {

    }
}