@file:Suppress("FunctionName")

package shuttle.client.compiler.reference.capability

import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.reference.ByteReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

internal interface IntRangeable {

    fun RangeTo(other: ByteReference): IntReferenceRange

    fun RangeUntil(other: ByteReference): IntReferenceRange

    infix fun DownTo(other: ByteReference): Progression<IntReference, IntReference>

    fun RangeTo(other: ShortReference): IntReferenceRange

    fun RangeUntil(other: ShortReference): IntReferenceRange

    infix fun DownTo(other: ShortReference): Progression<IntReference, IntReference>

    fun RangeTo(other: IntReference): IntReferenceRange

    fun RangeUntil(other: IntReference): IntReferenceRange

    infix fun DownTo(other: IntReference): Progression<IntReference, IntReference>

    fun RangeTo(other: LongReference): LongReferenceRange

    fun RangeUntil(other: LongReference): LongReferenceRange

    infix fun DownTo(other: LongReference): Progression<LongReference, LongReference>
}
