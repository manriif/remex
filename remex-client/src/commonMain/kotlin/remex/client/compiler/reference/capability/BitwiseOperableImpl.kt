package remex.client.compiler.reference.capability

import remex.client.compiler.block.HasOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.AndBitwiseOperationInstruction
import remex.internal.instruction.NotBitwiseOperationInstruction
import remex.internal.instruction.OrBitwiseOperationInstruction
import remex.internal.instruction.ShlShiftBitwiseOperationInstruction
import remex.internal.instruction.ShrShiftBitwiseOperationInstruction
import remex.internal.instruction.UshrShiftBitwiseOperationInstruction
import remex.internal.instruction.XorBitwiseOperationInstruction
import remex.reference.BuiltinReference
import remex.reference.IntReference

/**
 * The bitwise operations of an Int or a Long, which give a value of its type.
 */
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
