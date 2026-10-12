package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.client.compiler.reference.PrimitiveReference

private class ShortReferenceImpl(source: StackValueSource) :
    ShortReference(),
    NumberReferenceInternal<ShortReference>,
    PrimitiveInternal<Short, ShortReference> by PrimitiveReference(short, source),
    NumberReferenceBase by NumberReferenceBaseImpl(source),
    IntReferenceBase by IntReferenceBaseImpl(source) {

    override fun Inc(): ShortReference =
        ShortReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): ShortReference =
        ShortReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): ShortReference = this

    override fun UnaryMinus(): ShortReference =
        ShortReference(operate(Operation.Arithmetic.Neg))
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun ShortReference(source: StackValueSource): ShortReference =
    ShortReferenceImpl(source)