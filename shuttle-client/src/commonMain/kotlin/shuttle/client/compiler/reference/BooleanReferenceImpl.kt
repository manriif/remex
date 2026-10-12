package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class BooleanReferenceImpl(operand: Operand) :
    BooleanReference(),
    PrimitiveReferenceInternal<Boolean, BooleanReference> by
    PrimitiveReferenceImpl(boolean, operand) {

    override fun And(other: BooleanReference) =
        PrimitiveType.boolean(operate(other, Operation.Logical.And))

    override fun Or(other: BooleanReference) =
        PrimitiveType.boolean(operate(other, Operation.Logical.Or))

    override fun Not(): BooleanReference = PrimitiveType.boolean(operate(Operation.Logical.Not))
}