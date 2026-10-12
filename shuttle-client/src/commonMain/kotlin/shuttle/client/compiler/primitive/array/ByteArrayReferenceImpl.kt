package shuttle.client.compiler.primitive.array

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.client.compiler.reference.PrimitiveReference

private class ByteArrayReferenceImpl(source: StackValueSource) :
    ByteArrayReference(),
    PrimitiveInternal<ByteArray, ByteArrayReference> by PrimitiveReference(byteArray, source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun ByteArrayReference(source: StackValueSource): ByteArrayReference =
    ByteArrayReferenceImpl(source)