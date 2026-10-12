@file:Suppress("FunctionName", "SpellCheckingInspection")

package shuttle.client.dsl.range

public interface Rangeable<T, R> {

    public fun RangeTo(other: T): R

    public operator fun rangeTo(other: T): R = RangeTo(other)

    public fun RangeUntil(other: T): R

    public operator fun rangeUntil(other: T): R = RangeUntil(other)
}