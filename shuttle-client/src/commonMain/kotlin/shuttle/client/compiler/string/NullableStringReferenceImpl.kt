package shuttle.client.compiler.string

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class NullableStringReferenceImpl(source: StackValueSource) :
    NullableStringReference(),
    PrimitiveReference<NullableStringReference> by PrimitiveReferenceImpl(source),
    StringReferenceBase by StringReferenceBaseImpl(source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun NullableStringReference(source: StackValueSource): NullableStringReference =
    NullableStringReferenceImpl(source)