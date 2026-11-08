package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.FloatReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.enumerable.FloatReferenceRange
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference

internal class FloatReferenceImpl(operand: Operand) :
    FloatReference,
    BuiltinReferenceInternal<FloatReference> by BuiltinReferenceImpl(BuiltinType.Float, operand),
    Numeric<FloatReference> by NumericImpl(BuiltinType.Float, operand) {

    fun Plus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Minus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Times(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Div(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Rem(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun RangeTo(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other)

    fun RangeUntil(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other, endExclusive = true)

    override fun toString(): String = referenceToString()
}

internal val FloatReference.impl: FloatReferenceImpl
    get() = resolved()
