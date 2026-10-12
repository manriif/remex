package shuttle.client.compiler.primitive.string

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.client.compiler.reference.PrimitiveReference

private class StringReferenceImpl(source: StackValueSource) :
    StringReference(),
    PrimitiveInternal<String, StringReference> by PrimitiveReference(string, source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun StringReference(source: StackValueSource): StringReference =
    StringReferenceImpl(source)