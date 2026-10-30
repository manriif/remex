package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.instruction.AndLogicalOperationInstruction
import shuttle.instruction.NotLogicalOperationInstruction
import shuttle.instruction.OrLogicalOperationInstruction

internal class BooleanReferenceImpl(operand: Operand) :
    BooleanReference(),
    BuiltinReferenceInternal<BooleanReference> by BuiltinReferenceImpl(
        BuiltinType.Boolean,
        operand
    ) {

    override fun And(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, AndLogicalOperationInstruction))

    override fun Or(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, OrLogicalOperationInstruction))

    override fun Not(): BooleanReference =
        BuiltinType.Boolean(operation(NotLogicalOperationInstruction))
}