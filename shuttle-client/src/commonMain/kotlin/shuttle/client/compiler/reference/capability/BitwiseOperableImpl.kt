package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.operand.operation
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction
import shuttle.reference.BuiltinReference
import shuttle.reference.IntReference

// The bitwise operations of an Int or a Long, which give a value of its type.
internal class BitwiseOperableImpl<N : BuiltinReference<N>>(
    private val type: BuiltinType<*, N>,
    override val operand: Operand
) : BitwiseOperable<N>,
    HasOperand {

    override fun And(other: N): N = type(operation(other, AndBitwiseOperationInstruction))

    override fun Or(other: N): N = type(operation(other, OrBitwiseOperationInstruction))

    override fun Xor(other: N): N = type(operation(other, XorBitwiseOperationInstruction))

    override fun Inv(): N = type(operation(NotBitwiseOperationInstruction))

    override fun Shl(bitCount: IntReference): N =
        type(operation(bitCount, ShlShiftBitwiseOperationInstruction))

    override fun Shr(bitCount: IntReference): N =
        type(operation(bitCount, ShrShiftBitwiseOperationInstruction))

    override fun Ushr(bitCount: IntReference): N =
        type(operation(bitCount, UshrShiftBitwiseOperationInstruction))
}
