@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.FloatReferenceRange
import shuttle.primitive.FloatPrimitive

public abstract class FloatReference internal constructor() :
    NumberReference<FloatReference>(),
    FloatPrimitive {

    public abstract fun Plus(other: ByteReference): FloatReference

    public operator fun plus(other: ByteReference): FloatReference = Plus(other)

    public abstract fun Plus(other: ShortReference): FloatReference

    public operator fun plus(other: ShortReference): FloatReference = Plus(other)

    public abstract fun Plus(other: IntReference): FloatReference

    public operator fun plus(other: IntReference): FloatReference = Plus(other)

    public abstract fun Plus(other: LongReference): FloatReference

    public operator fun plus(other: LongReference): FloatReference = Plus(other)

    public abstract fun Plus(other: FloatReference): FloatReference

    public operator fun plus(other: FloatReference): FloatReference = Plus(other)

    public abstract fun Plus(other: DoubleReference): DoubleReference

    public operator fun plus(other: DoubleReference): DoubleReference = Plus(other)

    public abstract fun Minus(other: ByteReference): FloatReference

    public operator fun minus(other: ByteReference): FloatReference = Minus(other)

    public abstract fun Minus(other: ShortReference): FloatReference

    public operator fun minus(other: ShortReference): FloatReference = Minus(other)

    public abstract fun Minus(other: IntReference): FloatReference

    public operator fun minus(other: IntReference): FloatReference = Minus(other)

    public abstract fun Minus(other: LongReference): FloatReference

    public operator fun minus(other: LongReference): FloatReference = Minus(other)

    public abstract fun Minus(other: FloatReference): FloatReference

    public operator fun minus(other: FloatReference): FloatReference = Minus(other)

    public abstract fun Minus(other: DoubleReference): DoubleReference

    public operator fun minus(other: DoubleReference): DoubleReference = Minus(other)

    public abstract fun Times(other: ByteReference): FloatReference

    public operator fun times(other: ByteReference): FloatReference = Times(other)

    public abstract fun Times(other: ShortReference): FloatReference

    public operator fun times(other: ShortReference): FloatReference = Times(other)

    public abstract fun Times(other: IntReference): FloatReference

    public operator fun times(other: IntReference): FloatReference = Times(other)

    public abstract fun Times(other: LongReference): FloatReference

    public operator fun times(other: LongReference): FloatReference = Times(other)

    public abstract fun Times(other: FloatReference): FloatReference

    public operator fun times(other: FloatReference): FloatReference = Times(other)

    public abstract fun Times(other: DoubleReference): DoubleReference

    public operator fun times(other: DoubleReference): DoubleReference = Times(other)

    public abstract fun Div(other: ByteReference): FloatReference

    public operator fun div(other: ByteReference): FloatReference = Div(other)

    public abstract fun Div(other: ShortReference): FloatReference

    public operator fun div(other: ShortReference): FloatReference = Div(other)

    public abstract fun Div(other: IntReference): FloatReference

    public operator fun div(other: IntReference): FloatReference = Div(other)

    public abstract fun Div(other: LongReference): FloatReference

    public operator fun div(other: LongReference): FloatReference = Div(other)

    public abstract fun Div(other: FloatReference): FloatReference

    public operator fun div(other: FloatReference): FloatReference = Div(other)

    public abstract fun Div(other: DoubleReference): DoubleReference

    public operator fun div(other: DoubleReference): DoubleReference = Div(other)

    public abstract fun Rem(other: ByteReference): FloatReference

    public operator fun rem(other: ByteReference): FloatReference = Rem(other)

    public abstract fun Rem(other: ShortReference): FloatReference

    public operator fun rem(other: ShortReference): FloatReference = Rem(other)

    public abstract fun Rem(other: IntReference): FloatReference

    public operator fun rem(other: IntReference): FloatReference = Rem(other)

    public abstract fun Rem(other: LongReference): FloatReference

    public operator fun rem(other: LongReference): FloatReference = Rem(other)

    public abstract fun Rem(other: FloatReference): FloatReference

    public operator fun rem(other: FloatReference): FloatReference = Rem(other)

    public abstract fun Rem(other: DoubleReference): DoubleReference

    public operator fun rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public abstract fun RangeTo(other: FloatReference): FloatReferenceRange

    public operator fun rangeTo(other: FloatReference): FloatReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: FloatReference): FloatReferenceRange

    public operator fun rangeUntil(other: FloatReference): FloatReferenceRange = RangeUntil(other)
}
