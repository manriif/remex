package shuttle.client.compiler.primitive.string

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class StringReference:
    PrimitiveReference<String, StringReference>,
    StringReferenceBase