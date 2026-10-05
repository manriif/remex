package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class BooleanReferenceImpl(override val source: StackValueSource) :
    BooleanReference(),
    PrimitiveReference<BooleanReference> by PrimitiveReferenceImpl(source),
    EvaluationInternal by BooleanInternalImpl(source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun BooleanReference(source: StackValueSource): BooleanReference =
    BooleanReferenceImpl(source)