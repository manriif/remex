@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.arithmetic
import shuttle.client.compiler.reference.impl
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

public interface LongOperations {

    public fun LongReference.Plus(other: ByteReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.plus(other: ByteReference): LongReference = Plus(other)

    public fun LongReference.Plus(other: ShortReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.plus(other: ShortReference): LongReference = Plus(other)

    public fun LongReference.Plus(other: IntReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.plus(other: IntReference): LongReference = Plus(other)

    public fun LongReference.Plus(other: LongReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.plus(other: LongReference): LongReference = Plus(other)

    public fun LongReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun LongReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun LongReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun LongReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun LongReference.Minus(other: ByteReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.minus(other: ByteReference): LongReference = Minus(other)

    public fun LongReference.Minus(other: ShortReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.minus(other: ShortReference): LongReference = Minus(other)

    public fun LongReference.Minus(other: IntReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.minus(other: IntReference): LongReference = Minus(other)

    public fun LongReference.Minus(other: LongReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.minus(other: LongReference): LongReference = Minus(other)

    public fun LongReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun LongReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun LongReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun LongReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun LongReference.Times(other: ByteReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.times(other: ByteReference): LongReference = Times(other)

    public fun LongReference.Times(other: ShortReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.times(other: ShortReference): LongReference = Times(other)

    public fun LongReference.Times(other: IntReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.times(other: IntReference): LongReference = Times(other)

    public fun LongReference.Times(other: LongReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.times(other: LongReference): LongReference = Times(other)

    public fun LongReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun LongReference.times(other: FloatReference): FloatReference = Times(other)

    public fun LongReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun LongReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun LongReference.Div(other: ByteReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.div(other: ByteReference): LongReference = Div(other)

    public fun LongReference.Div(other: ShortReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.div(other: ShortReference): LongReference = Div(other)

    public fun LongReference.Div(other: IntReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.div(other: IntReference): LongReference = Div(other)

    public fun LongReference.Div(other: LongReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.div(other: LongReference): LongReference = Div(other)

    public fun LongReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun LongReference.div(other: FloatReference): FloatReference = Div(other)

    public fun LongReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun LongReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun LongReference.Rem(other: ByteReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.rem(other: ByteReference): LongReference = Rem(other)

    public fun LongReference.Rem(other: ShortReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.rem(other: ShortReference): LongReference = Rem(other)

    public fun LongReference.Rem(other: IntReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.rem(other: IntReference): LongReference = Rem(other)

    public fun LongReference.Rem(other: LongReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    public operator fun LongReference.rem(other: LongReference): LongReference = Rem(other)

    public fun LongReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun LongReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun LongReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun LongReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    public fun LongReference.ToByte(): ByteReference = impl.ToByte()

    public fun LongReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Bitwise
    ///////////////////////////////////////////////////////////////////////////

    public infix fun LongReference.And(other: LongReference): LongReference = impl.And(other)

    public infix fun LongReference.Or(other: LongReference): LongReference = impl.Or(other)

    public infix fun LongReference.Xor(other: LongReference): LongReference = impl.Xor(other)

    public fun LongReference.Inv(): LongReference = impl.Inv()

    public infix fun LongReference.Shl(bitCount: IntReference): LongReference = impl.Shl(bitCount)

    public infix fun LongReference.Shr(bitCount: IntReference): LongReference = impl.Shr(bitCount)

    public infix fun LongReference.Ushr(bitCount: IntReference): LongReference = impl.Ushr(bitCount)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun LongReference.RangeTo(other: LongReference): LongReferenceRange = impl.RangeTo(other)

    public operator fun LongReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    public fun LongReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun LongReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun LongReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    public fun LongReference.RangeTo(other: ByteReference): LongReferenceRange = impl.RangeTo(other)

    public operator fun LongReference.rangeTo(other: ByteReference): LongReferenceRange =
        RangeTo(other)

    public fun LongReference.RangeUntil(other: ByteReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun LongReference.rangeUntil(other: ByteReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun LongReference.DownTo(
        other: ByteReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    public fun LongReference.RangeTo(other: ShortReference): LongReferenceRange =
        impl.RangeTo(other)

    public operator fun LongReference.rangeTo(other: ShortReference): LongReferenceRange =
        RangeTo(other)

    public fun LongReference.RangeUntil(other: ShortReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun LongReference.rangeUntil(other: ShortReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun LongReference.DownTo(
        other: ShortReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    public fun LongReference.RangeTo(other: IntReference): LongReferenceRange = impl.RangeTo(other)

    public operator fun LongReference.rangeTo(other: IntReference): LongReferenceRange =
        RangeTo(other)

    public fun LongReference.RangeUntil(other: IntReference): LongReferenceRange =
        impl.RangeUntil(other)

    public operator fun LongReference.rangeUntil(other: IntReference): LongReferenceRange =
        RangeUntil(other)

    public infix fun LongReference.DownTo(
        other: IntReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
