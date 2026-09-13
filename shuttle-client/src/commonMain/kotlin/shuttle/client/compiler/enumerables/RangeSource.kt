@file:Suppress("FunctionName")

package shuttle.client.compiler.enumerables

public interface RangeSource<T, R> {

    public fun RangeTo(other: T): R

    public operator fun rangeTo(other: T): R = RangeTo(other)

    public fun RangeUntil(other: T): R

    public operator fun rangeUntil(other: T): R = RangeUntil(other)
}