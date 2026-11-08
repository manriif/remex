@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.reference.ByteReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

public interface ShortOperations {

    public fun ShortReference.Plus(other: ByteReference): IntReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: ByteReference): IntReference = Plus(other)

    public fun ShortReference.Plus(other: ShortReference): IntReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: ShortReference): IntReference = Plus(other)

    public fun ShortReference.Plus(other: IntReference): IntReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: IntReference): IntReference = Plus(other)

    public fun ShortReference.Plus(other: LongReference): LongReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: LongReference): LongReference = Plus(other)

    public fun ShortReference.Plus(other: FloatReference): FloatReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun ShortReference.Plus(other: DoubleReference): DoubleReference = impl.Plus(other)

    public operator fun ShortReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun ShortReference.Minus(other: ByteReference): IntReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: ByteReference): IntReference = Minus(other)

    public fun ShortReference.Minus(other: ShortReference): IntReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: ShortReference): IntReference = Minus(other)

    public fun ShortReference.Minus(other: IntReference): IntReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: IntReference): IntReference = Minus(other)

    public fun ShortReference.Minus(other: LongReference): LongReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: LongReference): LongReference = Minus(other)

    public fun ShortReference.Minus(other: FloatReference): FloatReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun ShortReference.Minus(other: DoubleReference): DoubleReference = impl.Minus(other)

    public operator fun ShortReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun ShortReference.Times(other: ByteReference): IntReference = impl.Times(other)

    public operator fun ShortReference.times(other: ByteReference): IntReference = Times(other)

    public fun ShortReference.Times(other: ShortReference): IntReference = impl.Times(other)

    public operator fun ShortReference.times(other: ShortReference): IntReference = Times(other)

    public fun ShortReference.Times(other: IntReference): IntReference = impl.Times(other)

    public operator fun ShortReference.times(other: IntReference): IntReference = Times(other)

    public fun ShortReference.Times(other: LongReference): LongReference = impl.Times(other)

    public operator fun ShortReference.times(other: LongReference): LongReference = Times(other)

    public fun ShortReference.Times(other: FloatReference): FloatReference = impl.Times(other)

    public operator fun ShortReference.times(other: FloatReference): FloatReference = Times(other)

    public fun ShortReference.Times(other: DoubleReference): DoubleReference = impl.Times(other)

    public operator fun ShortReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun ShortReference.Div(other: ByteReference): IntReference = impl.Div(other)

    public operator fun ShortReference.div(other: ByteReference): IntReference = Div(other)

    public fun ShortReference.Div(other: ShortReference): IntReference = impl.Div(other)

    public operator fun ShortReference.div(other: ShortReference): IntReference = Div(other)

    public fun ShortReference.Div(other: IntReference): IntReference = impl.Div(other)

    public operator fun ShortReference.div(other: IntReference): IntReference = Div(other)

    public fun ShortReference.Div(other: LongReference): LongReference = impl.Div(other)

    public operator fun ShortReference.div(other: LongReference): LongReference = Div(other)

    public fun ShortReference.Div(other: FloatReference): FloatReference = impl.Div(other)

    public operator fun ShortReference.div(other: FloatReference): FloatReference = Div(other)

    public fun ShortReference.Div(other: DoubleReference): DoubleReference = impl.Div(other)

    public operator fun ShortReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun ShortReference.Rem(other: ByteReference): IntReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: ByteReference): IntReference = Rem(other)

    public fun ShortReference.Rem(other: ShortReference): IntReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: ShortReference): IntReference = Rem(other)

    public fun ShortReference.Rem(other: IntReference): IntReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: IntReference): IntReference = Rem(other)

    public fun ShortReference.Rem(other: LongReference): LongReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: LongReference): LongReference = Rem(other)

    public fun ShortReference.Rem(other: FloatReference): FloatReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun ShortReference.Rem(other: DoubleReference): DoubleReference = impl.Rem(other)

    public operator fun ShortReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    public fun ShortReference.ToByte(): ByteReference = impl.ToByte()

    public fun ShortReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun ShortReference.RangeTo(other: ByteReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun ShortReference.rangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other)

    public fun ShortReference.RangeUntil(other: ByteReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ShortReference.rangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ShortReference.DownTo(
        other: ByteReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ShortReference.RangeTo(other: ShortReference): IntReferenceRange =
        impl.RangeTo(other)

    public operator fun ShortReference.rangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other)

    public fun ShortReference.RangeUntil(other: ShortReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ShortReference.rangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ShortReference.DownTo(
        other: ShortReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ShortReference.RangeTo(other: IntReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun ShortReference.rangeTo(other: IntReference): IntReferenceRange =
        RangeTo(other)

    public fun ShortReference.RangeUntil(other: IntReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ShortReference.rangeUntil(other: IntReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ShortReference.DownTo(
        other: IntReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ShortReference.RangeTo(other: LongReference): LongReferenceRange =
        impl.RangeTo(other)

    public operator fun ShortReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    public fun ShortReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun ShortReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun ShortReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
