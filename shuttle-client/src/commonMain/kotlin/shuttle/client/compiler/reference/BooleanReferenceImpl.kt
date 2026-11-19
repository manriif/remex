package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.internal.instruction.AndLogicalOperationInstruction
import shuttle.internal.instruction.NotLogicalOperationInstruction
import shuttle.internal.instruction.OrLogicalOperationInstruction
import shuttle.reference.BooleanReference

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
