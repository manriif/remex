@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.enumerable.DoubleReferenceRange
import shuttle.reference.ByteReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

public interface DoubleOperations {

    public fun DoubleReference.Plus(other: ByteReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: ByteReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: ShortReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: ShortReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: IntReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: IntReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: LongReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: LongReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: FloatReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: FloatReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: DoubleReference): DoubleReference = impl.Plus(other)

    public operator fun DoubleReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun DoubleReference.Minus(other: ByteReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: ByteReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: ShortReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: ShortReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: IntReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: IntReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: LongReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: LongReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: FloatReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: FloatReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: DoubleReference): DoubleReference = impl.Minus(other)

    public operator fun DoubleReference.minus(other: DoubleReference): DoubleReference =
        Minus(other)

    public fun DoubleReference.Times(other: ByteReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: ByteReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: ShortReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: ShortReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: IntReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: IntReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: LongReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: LongReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: FloatReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: FloatReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: DoubleReference): DoubleReference = impl.Times(other)

    public operator fun DoubleReference.times(other: DoubleReference): DoubleReference =
        Times(other)

    public fun DoubleReference.Div(other: ByteReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: ByteReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: ShortReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: ShortReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: IntReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: IntReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: LongReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: LongReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: FloatReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: FloatReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: DoubleReference): DoubleReference = impl.Div(other)

    public operator fun DoubleReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun DoubleReference.Rem(other: ByteReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: ByteReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: ShortReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: ShortReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: IntReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: IntReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: LongReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: LongReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: FloatReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: FloatReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: DoubleReference): DoubleReference = impl.Rem(other)

    public operator fun DoubleReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun DoubleReference.RangeTo(other: DoubleReference): DoubleReferenceRange =
        impl.RangeTo(other)

    public operator fun DoubleReference.rangeTo(other: DoubleReference): DoubleReferenceRange =
        RangeTo(other)

    public fun DoubleReference.RangeUntil(other: DoubleReference): DoubleReferenceRange =
        impl.RangeUntil(other)

    public operator fun DoubleReference.rangeUntil(other: DoubleReference): DoubleReferenceRange =
        RangeUntil(other)
}
