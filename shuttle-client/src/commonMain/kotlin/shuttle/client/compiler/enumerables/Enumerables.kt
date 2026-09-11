package shuttle.client.compiler.enumerables

import shuttle.client.compiler.references.ReadableVariable
import shuttle.value.Value

internal sealed class EnumerableImpl<T>: Enumerable<T> {

}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class RangeImpl<T>(
    private val first: ReadableVariable<T>,
    private val last: ReadableVariable<T>,
    private val step: Value<T>
) : Enumerable.Range<T> {

}