@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.arithmetic
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.range.FloatReferenceRange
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

public interface FloatOperations {

    public fun FloatReference.Plus(other: ByteReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.plus(other: ByteReference): FloatReference = Plus(other)

    public fun FloatReference.Plus(other: ShortReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.plus(other: ShortReference): FloatReference = Plus(other)

    public fun FloatReference.Plus(other: IntReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.plus(other: IntReference): FloatReference = Plus(other)

    public fun FloatReference.Plus(other: LongReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.plus(other: LongReference): FloatReference = Plus(other)

    public fun FloatReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.plus(other: FloatReference): FloatReference = Plus(other)

    public fun FloatReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun FloatReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun FloatReference.Minus(other: ByteReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.minus(other: ByteReference): FloatReference = Minus(other)

    public fun FloatReference.Minus(other: ShortReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.minus(other: ShortReference): FloatReference = Minus(other)

    public fun FloatReference.Minus(other: IntReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.minus(other: IntReference): FloatReference = Minus(other)

    public fun FloatReference.Minus(other: LongReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.minus(other: LongReference): FloatReference = Minus(other)

    public fun FloatReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.minus(other: FloatReference): FloatReference = Minus(other)

    public fun FloatReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun FloatReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun FloatReference.Times(other: ByteReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.times(other: ByteReference): FloatReference = Times(other)

    public fun FloatReference.Times(other: ShortReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.times(other: ShortReference): FloatReference = Times(other)

    public fun FloatReference.Times(other: IntReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.times(other: IntReference): FloatReference = Times(other)

    public fun FloatReference.Times(other: LongReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.times(other: LongReference): FloatReference = Times(other)

    public fun FloatReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.times(other: FloatReference): FloatReference = Times(other)

    public fun FloatReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun FloatReference.times(other: DoubleReference): DoubleReference = Times(other)

    public fun FloatReference.Div(other: ByteReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.div(other: ByteReference): FloatReference = Div(other)

    public fun FloatReference.Div(other: ShortReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.div(other: ShortReference): FloatReference = Div(other)

    public fun FloatReference.Div(other: IntReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.div(other: IntReference): FloatReference = Div(other)

    public fun FloatReference.Div(other: LongReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.div(other: LongReference): FloatReference = Div(other)

    public fun FloatReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.div(other: FloatReference): FloatReference = Div(other)

    public fun FloatReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun FloatReference.div(other: DoubleReference): DoubleReference = Div(other)

    public fun FloatReference.Rem(other: ByteReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.rem(other: ByteReference): FloatReference = Rem(other)

    public fun FloatReference.Rem(other: ShortReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.rem(other: ShortReference): FloatReference = Rem(other)

    public fun FloatReference.Rem(other: IntReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.rem(other: IntReference): FloatReference = Rem(other)

    public fun FloatReference.Rem(other: LongReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.rem(other: LongReference): FloatReference = Rem(other)

    public fun FloatReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    public operator fun FloatReference.rem(other: FloatReference): FloatReference = Rem(other)

    public fun FloatReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    public operator fun FloatReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun FloatReference.RangeTo(other: FloatReference): FloatReferenceRange =
        impl.RangeTo(other)

    public operator fun FloatReference.rangeTo(other: FloatReference): FloatReferenceRange =
        RangeTo(other)

    public fun FloatReference.RangeUntil(other: FloatReference): FloatReferenceRange =
        impl.RangeUntil(other)

    public operator fun FloatReference.rangeUntil(other: FloatReference): FloatReferenceRange =
        RangeUntil(other)
}
