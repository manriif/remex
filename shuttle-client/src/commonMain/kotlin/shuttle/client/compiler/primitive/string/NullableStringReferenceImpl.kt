package shuttle.client.compiler.primitive.string

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class NullableStringReferenceImpl(source: StackValueSource) :
    NullableStringReference(),
    PrimitiveReference<String?, NullableStringReference> by
    PrimitiveReferenceImpl(nullableString, source),
    StringReferenceBase by StringReferenceBaseImpl(source)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun NullableStringReference(source: StackValueSource): NullableStringReference =
    NullableStringReferenceImpl(source)