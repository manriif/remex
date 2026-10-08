package shuttle.client.compiler.primitive.array

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class ByteArrayReferenceImpl(source: StackValueSource) :
    ByteArrayReference(),
    PrimitiveReference<ByteArray, ByteArrayReference> by PrimitiveReferenceImpl(byteArray, source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun ByteArrayReference(source: StackValueSource): ByteArrayReference =
    ByteArrayReferenceImpl(source)