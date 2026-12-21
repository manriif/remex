package remex.client.compiler.reference.capability

import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.BinaryOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.BuiltinReference
import remex.reference.NumberReference

/**
 * An operation of two numbers. Like Kotlin's numeric promotion, its result is of the widest of
 * both types and Int, which the signature of each operation states. Adding or subtracting a
 * literal one to a number of the type of the result increments or decrements it.
 */
internal fun <R : BuiltinReference<R>, I> NumberReference<*>.arithmetic(
    other: NumberReference<*>,
    instruction: I,
    result: BuiltinType<*, R>
): R where I : Instruction, I : BinaryOperationInstruction {
    val receiver = referenceImpl
    val stepped = receiver.valueType == result.valueType && other.isLiteralOne()

    val operand = when {
        stepped && instruction == AddArithmeticOperationInstruction ->
            receiver.operation(IncArithmeticOperationInstruction)

        stepped && instruction == SubArithmeticOperationInstruction ->
            receiver.operation(DecArithmeticOperationInstruction)

        else -> receiver.operation(other, instruction)
    }

    return result(operand)
}

private fun NumberReference<*>.isLiteralOne(): Boolean {
    val literal = referenceImpl.operand as? LiteralOperand
    return (literal?.value?.value as? Number)?.toDouble() == 1.0
}
