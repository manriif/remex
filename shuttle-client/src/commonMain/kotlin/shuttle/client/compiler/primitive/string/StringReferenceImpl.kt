package shuttle.client.compiler.primitive.string

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class StringReferenceImpl(source: StackValueSource) :
    StringReference(),
    PrimitiveReference<String, StringReference> by PrimitiveReferenceImpl(string, source),
    StringReferenceBase by StringReferenceBaseImpl(source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun StringReference(source: StackValueSource): StringReference =
    StringReferenceImpl(source)