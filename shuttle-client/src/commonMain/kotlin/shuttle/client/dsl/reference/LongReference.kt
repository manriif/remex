@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.capability.BitwiseOperable
import shuttle.client.dsl.reference.capability.IntegerNarrowable
import shuttle.primitive.LongPrimitive

public abstract class LongReference internal constructor() :
    NumberReference<LongReference>(),
    LongPrimitive,
    BitwiseOperable<LongReference>,
    IntegerNarrowable {

    public abstract fun Plus(other: ByteReference): LongReference

    public operator fun plus(other: ByteReference): LongReference = Plus(other)

    public abstract fun Plus(other: ShortReference): LongReference

    public operator fun plus(other: ShortReference): LongReference = Plus(other)

    public abstract fun Plus(other: IntReference): LongReference

    public operator fun plus(other: IntReference): LongReference = Plus(other)

    public abstract fun Plus(other: LongReference): LongReference

    public operator fun plus(other: LongReference): LongReference = Plus(other)

    public abstract fun Plus(other: FloatReference): FloatReference

    public operator fun plus(other: FloatReference): FloatReference = Plus(other)

    public abstract fun Plus(other: DoubleReference): DoubleReference

    public operator fun plus(other: DoubleReference): DoubleReference = Plus(other)

    public abstract fun Minus(other: ByteReference): LongReference

    public operator fun minus(other: ByteReference): LongReference = Minus(other)

    public abstract fun Minus(other: ShortReference): LongReference

    public operator fun minus(other: ShortReference): LongReference = Minus(other)

    public abstract fun Minus(other: IntReference): LongReference

    public operator fun minus(other: IntReference): LongReference = Minus(other)

    public abstract fun Minus(other: LongReference): LongReference

    public operator fun minus(other: LongReference): LongReference = Minus(other)

    public abstract fun Minus(other: FloatReference): FloatReference

    public operator fun minus(other: FloatReference): FloatReference = Minus(other)

    public abstract fun Minus(other: DoubleReference): DoubleReference

    public operator fun minus(other: DoubleReference): DoubleReference = Minus(other)

    public abstract fun Times(other: ByteReference): LongReference

    public operator fun times(other: ByteReference): LongReference = Times(other)

    public abstract fun Times(other: ShortReference): LongReference

    public operator fun times(other: ShortReference): LongReference = Times(other)

    public abstract fun Times(other: IntReference): LongReference

    public operator fun times(other: IntReference): LongReference = Times(other)

    public abstract fun Times(other: LongReference): LongReference

    public operator fun times(other: LongReference): LongReference = Times(other)

    public abstract fun Times(other: FloatReference): FloatReference

    public operator fun times(other: FloatReference): FloatReference = Times(other)

    public abstract fun Times(other: DoubleReference): DoubleReference

    public operator fun times(other: DoubleReference): DoubleReference = Times(other)

    public abstract fun Div(other: ByteReference): LongReference

    public operator fun div(other: ByteReference): LongReference = Div(other)

    public abstract fun Div(other: ShortReference): LongReference

    public operator fun div(other: ShortReference): LongReference = Div(other)

    public abstract fun Div(other: IntReference): LongReference

    public operator fun div(other: IntReference): LongReference = Div(other)

    public abstract fun Div(other: LongReference): LongReference

    public operator fun div(other: LongReference): LongReference = Div(other)

    public abstract fun Div(other: FloatReference): FloatReference

    public operator fun div(other: FloatReference): FloatReference = Div(other)

    public abstract fun Div(other: DoubleReference): DoubleReference

    public operator fun div(other: DoubleReference): DoubleReference = Div(other)

    public abstract fun Rem(other: ByteReference): LongReference

    public operator fun rem(other: ByteReference): LongReference = Rem(other)

    public abstract fun Rem(other: ShortReference): LongReference

    public operator fun rem(other: ShortReference): LongReference = Rem(other)

    public abstract fun Rem(other: IntReference): LongReference

    public operator fun rem(other: IntReference): LongReference = Rem(other)

    public abstract fun Rem(other: LongReference): LongReference

    public operator fun rem(other: LongReference): LongReference = Rem(other)

    public abstract fun Rem(other: FloatReference): FloatReference

    public operator fun rem(other: FloatReference): FloatReference = Rem(other)

    public abstract fun Rem(other: DoubleReference): DoubleReference

    public operator fun rem(other: DoubleReference): DoubleReference = Rem(other)

    public abstract fun RangeTo(other: LongReference): LongReferenceRange

    public operator fun rangeTo(other: LongReference): LongReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: LongReference): LongReferenceRange

    public operator fun rangeUntil(other: LongReference): LongReferenceRange = RangeUntil(other)

    public abstract infix fun DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference>

    public abstract fun RangeTo(other: ByteReference): LongReferenceRange

    public operator fun rangeTo(other: ByteReference): LongReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: ByteReference): LongReferenceRange

    public operator fun rangeUntil(other: ByteReference): LongReferenceRange = RangeUntil(other)

    public abstract infix fun DownTo(
        other: ByteReference
    ): Progression<LongReference, LongReference>

    public abstract fun RangeTo(other: ShortReference): LongReferenceRange

    public operator fun rangeTo(other: ShortReference): LongReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: ShortReference): LongReferenceRange

    public operator fun rangeUntil(other: ShortReference): LongReferenceRange = RangeUntil(other)

    public abstract infix fun DownTo(
        other: ShortReference
    ): Progression<LongReference, LongReference>

    public abstract fun RangeTo(other: IntReference): LongReferenceRange

    public operator fun rangeTo(other: IntReference): LongReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: IntReference): LongReferenceRange

    public operator fun rangeUntil(other: IntReference): LongReferenceRange = RangeUntil(other)

    public abstract infix fun DownTo(
        other: IntReference
    ): Progression<LongReference, LongReference>
}
