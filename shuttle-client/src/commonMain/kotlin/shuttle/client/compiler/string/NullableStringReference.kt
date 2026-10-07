package shuttle.client.compiler.string

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class NullableStringReference :
    PrimitiveReference<String?, NullableStringReference>,
    StringReferenceBase