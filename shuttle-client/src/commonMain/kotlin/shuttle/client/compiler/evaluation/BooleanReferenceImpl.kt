package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class BooleanReferenceImpl(source: StackValueSource) :
    BooleanReference(),
    PrimitiveReference<Boolean, BooleanReference> by PrimitiveReferenceImpl(boolean, source) {

    override fun And(other: BooleanReference) =
        BooleanReference(operate(other, Operation.Logical.And))

    override fun Or(other: BooleanReference) =
        BooleanReference(operate(other, Operation.Logical.Or))

    override fun Not(): BooleanReference = BooleanReference(operate(Operation.Logical.Not))
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun BooleanReference(source: StackValueSource): BooleanReference =
    BooleanReferenceImpl(source)