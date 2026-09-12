package shuttle.client.compiler.enumerables

import shuttle.client.compiler.references.ReadableVariable
import shuttle.value.Value

internal sealed interface EnumerableImpl<T> : Enumerable<T> {

}

///////////////////////////////////////////////////////////////////////////
// Integer
///////////////////////////////////////////////////////////////////////////

internal interface IntegerEnumerableRange<T>: EnumerableImpl<T>, Enumerable.Range<T>

internal class IntegerEnumerableRangeImpl<T>(
    private val first: ReadableVariable<T>,
    private val last: ReadableVariable<T>,
    private val step: Value<T>
) : IntegerEnumerableRange<T>,
    EnumerableImpl<T>