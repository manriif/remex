package shuttle.client.compiler.string

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class NullableStringReference :
    PrimitiveReference<NullableStringReference>,
    StringReferenceBase