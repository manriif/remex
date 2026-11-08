package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.instruction.AndLogicalOperationInstruction
import shuttle.instruction.NotLogicalOperationInstruction
import shuttle.instruction.OrLogicalOperationInstruction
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
