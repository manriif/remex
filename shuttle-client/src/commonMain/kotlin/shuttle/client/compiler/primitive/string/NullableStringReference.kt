package shuttle.client.compiler.primitive.string

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class NullableStringReference :
    PrimitiveReference<String?, NullableStringReference>,
    StringReferenceBase