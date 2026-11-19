@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.arithmetic
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.range.DoubleReferenceRange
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

public interface DoubleOperations {

    public fun DoubleReference.Plus(other: ByteReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: ByteReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: ShortReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: ShortReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: IntReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: IntReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: LongReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: LongReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: FloatReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: FloatReference): DoubleReference = Plus(other)

    public fun DoubleReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun DoubleReference.Minus(other: ByteReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: ByteReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: ShortReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: ShortReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: IntReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: IntReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: LongReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: LongReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: FloatReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: FloatReference): DoubleReference = Minus(other)

    public fun DoubleReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.minus(other: DoubleReference): DoubleReference =
        Minus(other)

    public fun DoubleReference.Times(other: ByteReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: ByteReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: ShortReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: ShortReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: IntReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: IntReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: LongReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: LongReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: FloatReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: FloatReference): DoubleReference = Times(other)

    public fun DoubleReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.times(other: DoubleReference): DoubleReference =
        Times(other)

    public fun DoubleReference.Div(other: ByteReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: ByteReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: ShortReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: ShortReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: IntReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: IntReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: LongReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: LongReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: FloatReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: FloatReference): DoubleReference = Div(other)

    public fun DoubleReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun DoubleReference.Rem(other: ByteReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.rem(other: ByteReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: ShortReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.rem(other: ShortReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: IntReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.rem(other: IntReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: LongReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.rem(other: LongReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: FloatReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun DoubleReference.rem(other: FloatReference): DoubleReference = Rem(other)

    public fun DoubleReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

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
