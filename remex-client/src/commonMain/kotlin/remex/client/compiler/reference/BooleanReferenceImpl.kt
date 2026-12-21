@file:Suppress("FunctionName")

package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.ShortCircuitOperand
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.NotLogicalOperationInstruction
import remex.reference.BooleanReference

internal class BooleanReferenceImpl(operand: Operand) :
    BooleanReference,
    BuiltinReferenceInternal<BooleanReference> by BuiltinReferenceImpl(
        BuiltinType.Boolean,
        operand
    ) {

    fun And(other: BooleanReference) =
        BuiltinType.Boolean(ShortCircuitOperand(operand, other.impl.operand, decisive = false))

    fun Or(other: BooleanReference) =
        BuiltinType.Boolean(ShortCircuitOperand(operand, other.impl.operand, decisive = true))

    fun Not(): BooleanReference =
        BuiltinType.Boolean(operation(NotLogicalOperationInstruction))
}

internal val BooleanReference.impl: BooleanReferenceImpl
    get() = resolved()
