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

public interface ByteOperations {

    public fun ByteReference.Plus(other: ByteReference): IntReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: ByteReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: ShortReference): IntReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: ShortReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: IntReference): IntReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: IntReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: LongReference): LongReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: LongReference): LongReference = Plus(other)

    public fun ByteReference.Plus(other: FloatReference): FloatReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun ByteReference.Plus(other: DoubleReference): DoubleReference = impl.Plus(other)

    public operator fun ByteReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun ByteReference.Minus(other: ByteReference): IntReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: ByteReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: ShortReference): IntReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: ShortReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: IntReference): IntReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: IntReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: LongReference): LongReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: LongReference): LongReference = Minus(other)

    public fun ByteReference.Minus(other: FloatReference): FloatReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun ByteReference.Minus(other: DoubleReference): DoubleReference = impl.Minus(other)

    public operator fun ByteReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun ByteReference.Times(other: ByteReference): IntReference = impl.Times(other)

    public operator fun ByteReference.times(other: ByteReference): IntReference = Times(other)

    public fun ByteReference.Times(other: ShortReference): IntReference = impl.Times(other)

    public operator fun ByteReference.times(other: ShortReference): IntReference = Times(other)

    public fun ByteReference.Times(other: IntReference): IntReference = impl.Times(other)

    public operator fun ByteReference.times(other: IntReference): IntReference = Times(other)

    public fun ByteReference.Times(other: LongReference): LongReference = impl.Times(other)

    public operator fun ByteReference.times(other: LongReference): LongReference = Times(other)

    public fun ByteReference.Times(other: FloatReference): FloatReference = impl.Times(other)

    public operator fun ByteReference.times(other: FloatReference): FloatReference = Times(other)

    public fun ByteReference.Times(other: DoubleReference): DoubleReference = impl.Times(other)

    public operator fun ByteReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun ByteReference.Div(other: ByteReference): IntReference = impl.Div(other)

    public operator fun ByteReference.div(other: ByteReference): IntReference = Div(other)

    public fun ByteReference.Div(other: ShortReference): IntReference = impl.Div(other)

    public operator fun ByteReference.div(other: ShortReference): IntReference = Div(other)

    public fun ByteReference.Div(other: IntReference): IntReference = impl.Div(other)

    public operator fun ByteReference.div(other: IntReference): IntReference = Div(other)

    public fun ByteReference.Div(other: LongReference): LongReference = impl.Div(other)

    public operator fun ByteReference.div(other: LongReference): LongReference = Div(other)

    public fun ByteReference.Div(other: FloatReference): FloatReference = impl.Div(other)

    public operator fun ByteReference.div(other: FloatReference): FloatReference = Div(other)

    public fun ByteReference.Div(other: DoubleReference): DoubleReference = impl.Div(other)

    public operator fun ByteReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun ByteReference.Rem(other: ByteReference): IntReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: ByteReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: ShortReference): IntReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: ShortReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: IntReference): IntReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: IntReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: LongReference): LongReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: LongReference): LongReference = Rem(other)

    public fun ByteReference.Rem(other: FloatReference): FloatReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun ByteReference.Rem(other: DoubleReference): DoubleReference = impl.Rem(other)

    public operator fun ByteReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    public fun ByteReference.ToByte(): ByteReference = impl.ToByte()

    public fun ByteReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun ByteReference.RangeTo(other: ByteReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun ByteReference.rangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other)

    public fun ByteReference.RangeUntil(other: ByteReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ByteReference.rangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ByteReference.DownTo(
        other: ByteReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ByteReference.RangeTo(other: ShortReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun ByteReference.rangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other)

    public fun ByteReference.RangeUntil(other: ShortReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ByteReference.rangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ByteReference.DownTo(
        other: ShortReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ByteReference.RangeTo(other: IntReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun ByteReference.rangeTo(other: IntReference): IntReferenceRange =
        RangeTo(other)

    public fun ByteReference.RangeUntil(other: IntReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun ByteReference.rangeUntil(other: IntReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun ByteReference.DownTo(
        other: IntReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun ByteReference.RangeTo(other: LongReference): LongReferenceRange = impl.RangeTo(other)

    public operator fun ByteReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    public fun ByteReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun ByteReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun ByteReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
