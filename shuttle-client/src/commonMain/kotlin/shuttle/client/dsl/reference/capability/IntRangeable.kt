@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.LongReferenceRange
import shuttle.client.dsl.range.Progression
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference

public interface IntRangeable {

    public fun RangeTo(other: ByteReference): IntReferenceRange

    public operator fun rangeTo(other: ByteReference): IntReferenceRange = RangeTo(other)

    public fun RangeUntil(other: ByteReference): IntReferenceRange

    public operator fun rangeUntil(other: ByteReference): IntReferenceRange = RangeUntil(other)

    public infix fun DownTo(other: ByteReference): Progression<IntReference, IntReference>

    public fun RangeTo(other: ShortReference): IntReferenceRange

    public operator fun rangeTo(other: ShortReference): IntReferenceRange = RangeTo(other)

    public fun RangeUntil(other: ShortReference): IntReferenceRange

    public operator fun rangeUntil(other: ShortReference): IntReferenceRange = RangeUntil(other)

    public infix fun DownTo(other: ShortReference): Progression<IntReference, IntReference>

    public fun RangeTo(other: IntReference): IntReferenceRange

    public operator fun rangeTo(other: IntReference): IntReferenceRange = RangeTo(other)

    public fun RangeUntil(other: IntReference): IntReferenceRange

    public operator fun rangeUntil(other: IntReference): IntReferenceRange = RangeUntil(other)

    public infix fun DownTo(other: IntReference): Progression<IntReference, IntReference>

    public fun RangeTo(other: LongReference): LongReferenceRange

    public operator fun rangeTo(other: LongReference): LongReferenceRange = RangeTo(other)

    public fun RangeUntil(other: LongReference): LongReferenceRange

    public operator fun rangeUntil(other: LongReference): LongReferenceRange = RangeUntil(other)

    public infix fun DownTo(other: LongReference): Progression<LongReference, LongReference>
}
