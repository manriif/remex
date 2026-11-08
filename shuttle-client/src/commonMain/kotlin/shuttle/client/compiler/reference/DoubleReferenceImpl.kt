package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.DoubleReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.enumerable.DoubleReferenceRange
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

internal class DoubleReferenceImpl(operand: Operand) :
    DoubleReference,
    BuiltinReferenceInternal<DoubleReference> by BuiltinReferenceImpl(BuiltinType.Double, operand),
    Numeric<DoubleReference> by NumericImpl(BuiltinType.Double, operand) {

    fun Plus(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Minus(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Times(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Div(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Rem(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    fun RangeTo(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other)

    fun RangeUntil(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other, endExclusive = true)

    override fun toString(): String = referenceToString()
}

internal val DoubleReference.impl: DoubleReferenceImpl
    get() = resolved()
