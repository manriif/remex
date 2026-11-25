@file:Suppress("FunctionName")

package remex.client.compiler.reference.capability

import remex.client.dsl.range.IntReferenceRange
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
import remex.reference.ByteReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference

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
