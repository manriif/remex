@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.arithmetic
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.LongReferenceRange
import shuttle.client.dsl.range.Progression
import shuttle.internal.instruction.AddArithmeticOperationInstruction
import shuttle.internal.instruction.DivArithmeticOperationInstruction
import shuttle.internal.instruction.MulArithmeticOperationInstruction
import shuttle.internal.instruction.RemArithmeticOperationInstruction
import shuttle.internal.instruction.SubArithmeticOperationInstruction
import shuttle.reference.ByteReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

public interface ByteOperations {

    public fun ByteReference.Plus(other: ByteReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.plus(other: ByteReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: ShortReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.plus(other: ShortReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: IntReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.plus(other: IntReference): IntReference = Plus(other)

    public fun ByteReference.Plus(other: LongReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun ByteReference.plus(other: LongReference): LongReference = Plus(other)

    public fun ByteReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun ByteReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun ByteReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun ByteReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun ByteReference.Minus(other: ByteReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.minus(other: ByteReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: ShortReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.minus(other: ShortReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: IntReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.minus(other: IntReference): IntReference = Minus(other)

    public fun ByteReference.Minus(other: LongReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun ByteReference.minus(other: LongReference): LongReference = Minus(other)

    public fun ByteReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun ByteReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun ByteReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun ByteReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun ByteReference.Times(other: ByteReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.times(other: ByteReference): IntReference = Times(other)

    public fun ByteReference.Times(other: ShortReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.times(other: ShortReference): IntReference = Times(other)

    public fun ByteReference.Times(other: IntReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.times(other: IntReference): IntReference = Times(other)

    public fun ByteReference.Times(other: LongReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun ByteReference.times(other: LongReference): LongReference = Times(other)

    public fun ByteReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun ByteReference.times(other: FloatReference): FloatReference = Times(other)

    public fun ByteReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun ByteReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun ByteReference.Div(other: ByteReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.div(other: ByteReference): IntReference = Div(other)

    public fun ByteReference.Div(other: ShortReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.div(other: ShortReference): IntReference = Div(other)

    public fun ByteReference.Div(other: IntReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.div(other: IntReference): IntReference = Div(other)

    public fun ByteReference.Div(other: LongReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun ByteReference.div(other: LongReference): LongReference = Div(other)

    public fun ByteReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun ByteReference.div(other: FloatReference): FloatReference = Div(other)

    public fun ByteReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun ByteReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun ByteReference.Rem(other: ByteReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.rem(other: ByteReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: ShortReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.rem(other: ShortReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: IntReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    public operator fun ByteReference.rem(other: IntReference): IntReference = Rem(other)

    public fun ByteReference.Rem(other: LongReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun ByteReference.rem(other: LongReference): LongReference = Rem(other)

    public fun ByteReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun ByteReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun ByteReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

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
