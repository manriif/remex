@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.DoubleReferenceRange
import shuttle.primitive.DoublePrimitive

public abstract class DoubleReference internal constructor() :
    NumberReference<DoubleReference>(),
    DoublePrimitive {

    public abstract fun Plus(other: ByteReference): DoubleReference

    public operator fun plus(other: ByteReference): DoubleReference = Plus(other)

    public abstract fun Plus(other: ShortReference): DoubleReference

    public operator fun plus(other: ShortReference): DoubleReference = Plus(other)

    public abstract fun Plus(other: IntReference): DoubleReference

    public operator fun plus(other: IntReference): DoubleReference = Plus(other)

    public abstract fun Plus(other: LongReference): DoubleReference

    public operator fun plus(other: LongReference): DoubleReference = Plus(other)

    public abstract fun Plus(other: FloatReference): DoubleReference

    public operator fun plus(other: FloatReference): DoubleReference = Plus(other)

    public abstract fun Plus(other: DoubleReference): DoubleReference

    public operator fun plus(other: DoubleReference): DoubleReference = Plus(other)

    public abstract fun Minus(other: ByteReference): DoubleReference

    public operator fun minus(other: ByteReference): DoubleReference = Minus(other)

    public abstract fun Minus(other: ShortReference): DoubleReference

    public operator fun minus(other: ShortReference): DoubleReference = Minus(other)

    public abstract fun Minus(other: IntReference): DoubleReference

    public operator fun minus(other: IntReference): DoubleReference = Minus(other)

    public abstract fun Minus(other: LongReference): DoubleReference

    public operator fun minus(other: LongReference): DoubleReference = Minus(other)

    public abstract fun Minus(other: FloatReference): DoubleReference

    public operator fun minus(other: FloatReference): DoubleReference = Minus(other)

    public abstract fun Minus(other: DoubleReference): DoubleReference

    public operator fun minus(other: DoubleReference): DoubleReference = Minus(other)

    public abstract fun Times(other: ByteReference): DoubleReference

    public operator fun times(other: ByteReference): DoubleReference = Times(other)

    public abstract fun Times(other: ShortReference): DoubleReference

    public operator fun times(other: ShortReference): DoubleReference = Times(other)

    public abstract fun Times(other: IntReference): DoubleReference

    public operator fun times(other: IntReference): DoubleReference = Times(other)

    public abstract fun Times(other: LongReference): DoubleReference

    public operator fun times(other: LongReference): DoubleReference = Times(other)

    public abstract fun Times(other: FloatReference): DoubleReference

    public operator fun times(other: FloatReference): DoubleReference = Times(other)

    public abstract fun Times(other: DoubleReference): DoubleReference

    public operator fun times(other: DoubleReference): DoubleReference = Times(other)

    public abstract fun Div(other: ByteReference): DoubleReference

    public operator fun div(other: ByteReference): DoubleReference = Div(other)

    public abstract fun Div(other: ShortReference): DoubleReference

    public operator fun div(other: ShortReference): DoubleReference = Div(other)

    public abstract fun Div(other: IntReference): DoubleReference

    public operator fun div(other: IntReference): DoubleReference = Div(other)

    public abstract fun Div(other: LongReference): DoubleReference

    public operator fun div(other: LongReference): DoubleReference = Div(other)

    public abstract fun Div(other: FloatReference): DoubleReference

    public operator fun div(other: FloatReference): DoubleReference = Div(other)

    public abstract fun Div(other: DoubleReference): DoubleReference

    public operator fun div(other: DoubleReference): DoubleReference = Div(other)

    public abstract fun Rem(other: ByteReference): DoubleReference

    public operator fun rem(other: ByteReference): DoubleReference = Rem(other)

    public abstract fun Rem(other: ShortReference): DoubleReference

    public operator fun rem(other: ShortReference): DoubleReference = Rem(other)

    public abstract fun Rem(other: IntReference): DoubleReference

    public operator fun rem(other: IntReference): DoubleReference = Rem(other)

    public abstract fun Rem(other: LongReference): DoubleReference

    public operator fun rem(other: LongReference): DoubleReference = Rem(other)

    public abstract fun Rem(other: FloatReference): DoubleReference

    public operator fun rem(other: FloatReference): DoubleReference = Rem(other)

    public abstract fun Rem(other: DoubleReference): DoubleReference

    public operator fun rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public abstract fun RangeTo(other: DoubleReference): DoubleReferenceRange

    public operator fun rangeTo(other: DoubleReference): DoubleReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: DoubleReference): DoubleReferenceRange

    public operator fun rangeUntil(other: DoubleReference): DoubleReferenceRange = RangeUntil(other)
}
