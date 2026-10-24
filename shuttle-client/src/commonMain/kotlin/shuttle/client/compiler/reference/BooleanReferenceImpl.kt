package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal

internal class BooleanReferenceImpl(operand: Operand) :
    BooleanReference(),
    BuiltinReferenceInternal<BooleanReference> by BuiltinReferenceImpl(
        BuiltinType.Boolean,
        operand
    ) {

    override fun And(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, Operation.Logical.And))

    override fun Or(other: BooleanReference) =
        BuiltinType.Boolean(operation(other, Operation.Logical.Or))

    override fun Not(): BooleanReference = BuiltinType.Boolean(operation(Operation.Logical.Not))
}