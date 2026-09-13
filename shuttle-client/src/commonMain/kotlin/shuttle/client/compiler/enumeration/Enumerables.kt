package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.StackValueSource

internal sealed interface EnumerableInternal<T> : Enumerable<T> {

}

///////////////////////////////////////////////////////////////////////////
// Progression
///////////////////////////////////////////////////////////////////////////

internal interface ProgressionInternal<T> : EnumerableInternal<T>, Enumerable.Progression<T>

internal class ProgressionInternalImpl<T>(
    private val start: StackValueSource,
    private val endInclusive: StackValueSource,
    private val step: StackValueSource
) : ProgressionInternal<T> {

}