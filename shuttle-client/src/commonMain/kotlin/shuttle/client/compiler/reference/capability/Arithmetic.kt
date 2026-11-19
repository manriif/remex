package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.internal.instruction.BinaryOperationInstruction
import shuttle.internal.instruction.Instruction
import shuttle.reference.BuiltinReference
import shuttle.reference.NumberReference

// An operation of two numbers. Like Kotlin's numeric promotion, its result is of the widest of
// both types and Int, which the signature of each operation states.
internal fun <R : BuiltinReference<R>, I> NumberReference<*>.arithmetic(
    other: NumberReference<*>,
    instruction: I,
    result: BuiltinType<*, R>
): R where I : Instruction, I : BinaryOperationInstruction =
    result(referenceImpl.operation(other, instruction))
