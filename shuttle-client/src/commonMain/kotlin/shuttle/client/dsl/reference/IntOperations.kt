@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

public interface IntOperations {

    public fun IntReference.ToChar(): CharReference = impl.ToChar()

    public fun IntReference.Plus(other: ByteReference): IntReference = impl.Plus(other)

    public operator fun IntReference.plus(other: ByteReference): IntReference = Plus(other)

    public fun IntReference.Plus(other: ShortReference): IntReference = impl.Plus(other)

    public operator fun IntReference.plus(other: ShortReference): IntReference = Plus(other)

    public fun IntReference.Plus(other: IntReference): IntReference = impl.Plus(other)

    public operator fun IntReference.plus(other: IntReference): IntReference = Plus(other)

    public fun IntReference.Plus(other: LongReference): LongReference = impl.Plus(other)

    public operator fun IntReference.plus(other: LongReference): LongReference = Plus(other)

    public fun IntReference.Plus(other: FloatReference): FloatReference = impl.Plus(other)

    public operator fun IntReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun IntReference.Plus(other: DoubleReference): DoubleReference = impl.Plus(other)

    public operator fun IntReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun IntReference.Minus(other: ByteReference): IntReference = impl.Minus(other)

    public operator fun IntReference.minus(other: ByteReference): IntReference = Minus(other)

    public fun IntReference.Minus(other: ShortReference): IntReference = impl.Minus(other)

    public operator fun IntReference.minus(other: ShortReference): IntReference = Minus(other)

    public fun IntReference.Minus(other: IntReference): IntReference = impl.Minus(other)

    public operator fun IntReference.minus(other: IntReference): IntReference = Minus(other)

    public fun IntReference.Minus(other: LongReference): LongReference = impl.Minus(other)

    public operator fun IntReference.minus(other: LongReference): LongReference = Minus(other)

    public fun IntReference.Minus(other: FloatReference): FloatReference = impl.Minus(other)

    public operator fun IntReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun IntReference.Minus(other: DoubleReference): DoubleReference = impl.Minus(other)

    public operator fun IntReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun IntReference.Times(other: ByteReference): IntReference = impl.Times(other)

    public operator fun IntReference.times(other: ByteReference): IntReference = Times(other)

    public fun IntReference.Times(other: ShortReference): IntReference = impl.Times(other)

    public operator fun IntReference.times(other: ShortReference): IntReference = Times(other)

    public fun IntReference.Times(other: IntReference): IntReference = impl.Times(other)

    public operator fun IntReference.times(other: IntReference): IntReference = Times(other)

    public fun IntReference.Times(other: LongReference): LongReference = impl.Times(other)

    public operator fun IntReference.times(other: LongReference): LongReference = Times(other)

    public fun IntReference.Times(other: FloatReference): FloatReference = impl.Times(other)

    public operator fun IntReference.times(other: FloatReference): FloatReference = Times(other)

    public fun IntReference.Times(other: DoubleReference): DoubleReference = impl.Times(other)

    public operator fun IntReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun IntReference.Div(other: ByteReference): IntReference = impl.Div(other)

    public operator fun IntReference.div(other: ByteReference): IntReference = Div(other)

    public fun IntReference.Div(other: ShortReference): IntReference = impl.Div(other)

    public operator fun IntReference.div(other: ShortReference): IntReference = Div(other)

    public fun IntReference.Div(other: IntReference): IntReference = impl.Div(other)

    public operator fun IntReference.div(other: IntReference): IntReference = Div(other)

    public fun IntReference.Div(other: LongReference): LongReference = impl.Div(other)

    public operator fun IntReference.div(other: LongReference): LongReference = Div(other)

    public fun IntReference.Div(other: FloatReference): FloatReference = impl.Div(other)

    public operator fun IntReference.div(other: FloatReference): FloatReference = Div(other)

    public fun IntReference.Div(other: DoubleReference): DoubleReference = impl.Div(other)

    public operator fun IntReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun IntReference.Rem(other: ByteReference): IntReference = impl.Rem(other)

    public operator fun IntReference.rem(other: ByteReference): IntReference = Rem(other)

    public fun IntReference.Rem(other: ShortReference): IntReference = impl.Rem(other)

    public operator fun IntReference.rem(other: ShortReference): IntReference = Rem(other)

    public fun IntReference.Rem(other: IntReference): IntReference = impl.Rem(other)

    public operator fun IntReference.rem(other: IntReference): IntReference = Rem(other)

    public fun IntReference.Rem(other: LongReference): LongReference = impl.Rem(other)

    public operator fun IntReference.rem(other: LongReference): LongReference = Rem(other)

    public fun IntReference.Rem(other: FloatReference): FloatReference = impl.Rem(other)

    public operator fun IntReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun IntReference.Rem(other: DoubleReference): DoubleReference = impl.Rem(other)

    public operator fun IntReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    public fun IntReference.ToByte(): ByteReference = impl.ToByte()

    public fun IntReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Bitwise
    ///////////////////////////////////////////////////////////////////////////

    public infix fun IntReference.And(other: IntReference): IntReference = impl.And(other)

    public infix fun IntReference.Or(other: IntReference): IntReference = impl.Or(other)

    public infix fun IntReference.Xor(other: IntReference): IntReference = impl.Xor(other)

    public fun IntReference.Inv(): IntReference = impl.Inv()

    public infix fun IntReference.Shl(bitCount: IntReference): IntReference = impl.Shl(bitCount)

    public infix fun IntReference.Shr(bitCount: IntReference): IntReference = impl.Shr(bitCount)

    public infix fun IntReference.Ushr(bitCount: IntReference): IntReference = impl.Ushr(bitCount)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun IntReference.RangeTo(other: ByteReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun IntReference.rangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other)

    public fun IntReference.RangeUntil(other: ByteReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun IntReference.rangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun IntReference.DownTo(
        other: ByteReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun IntReference.RangeTo(other: ShortReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun IntReference.rangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other)

    public fun IntReference.RangeUntil(other: ShortReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun IntReference.rangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun IntReference.DownTo(
        other: ShortReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun IntReference.RangeTo(other: IntReference): IntReferenceRange = impl.RangeTo(other)

    public operator fun IntReference.rangeTo(other: IntReference): IntReferenceRange =
        RangeTo(other)

    public fun IntReference.RangeUntil(other: IntReference): IntReferenceRange =
        impl.RangeUntil(other)

    public operator fun IntReference.rangeUntil(other: IntReference): IntReferenceRange =
        RangeUntil(other)

    public infix fun IntReference.DownTo(
        other: IntReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    public fun IntReference.RangeTo(other: LongReference): LongReferenceRange = impl.RangeTo(other)

    public operator fun IntReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    public fun IntReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun IntReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun IntReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
