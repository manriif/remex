package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.AndLogicalOperationInstruction
import remex.internal.instruction.NotLogicalOperationInstruction
import remex.internal.instruction.OrLogicalOperationInstruction
import remex.reference.BooleanReference

internal class BooleanReferenceImpl(operand: Operand) :
    BooleanReference,
    BuiltinReferenceInternal<BooleanReference> by BuiltinReferenceImpl(
        BuiltinType.Boolean,
        operand
    ) {

    fun And(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, AndLogicalOperationInstruction))

    fun Or(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, OrLogicalOperationInstruction))

    fun Not(): BooleanReference =
        BuiltinType.Boolean(operation(NotLogicalOperationInstruction))

    override fun toString(): String = referenceToString()
}

internal val BooleanReference.impl: BooleanReferenceImpl
    get() = resolved()
