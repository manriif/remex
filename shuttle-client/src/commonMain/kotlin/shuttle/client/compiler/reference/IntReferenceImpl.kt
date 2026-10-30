package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.NumberOperations
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.CharConversionInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction

internal class IntReferenceImpl(operand: Operand) :
    IntReference(),
    BuiltinReferenceInternal<IntReference> by BuiltinReferenceImpl(BuiltinType.Int, operand),
    NumberOperations<IntReference> by NumberOperationsImpl(BuiltinType.Int, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(operand) {

    override fun And(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, AndBitwiseOperationInstruction))

    override fun Or(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, OrBitwiseOperationInstruction))

    override fun Xor(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, XorBitwiseOperationInstruction))

    override fun Inv(): IntReference =
        BuiltinType.Int(operation(NotBitwiseOperationInstruction))

    override fun Shl(bitCount: IntReference): IntReference =
        BuiltinType.Int(operation(bitCount, ShlShiftBitwiseOperationInstruction))

    override fun Shr(bitCount: IntReference): IntReference =
        BuiltinType.Int(operation(bitCount, ShrShiftBitwiseOperationInstruction))

    override fun Ushr(bitCount: IntReference): IntReference =
        BuiltinType.Int(operation(bitCount, UshrShiftBitwiseOperationInstruction))

    override fun ToChar(): CharReference =
        BuiltinType.Char(operation(CharConversionInstruction))
}
