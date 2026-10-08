package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class ByteReferenceImpl(source: StackValueSource) :
    ByteReference(),
    NumberReferenceInternal<ByteReference>,
    PrimitiveReference<Byte, ByteReference> by PrimitiveReferenceImpl(byte, source),
    NumberReferenceBase by NumberReferenceBaseImpl(source),
    IntReferenceBase by IntReferenceBaseImpl(source) {

    override fun Inc(): ByteReference =
        ByteReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): ByteReference =
        ByteReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): ByteReference = this

    override fun UnaryMinus(): ByteReference =
        ByteReference(operate(Operation.Arithmetic.Neg))
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun ByteReference(source: StackValueSource): ByteReference =
    ByteReferenceImpl(source)