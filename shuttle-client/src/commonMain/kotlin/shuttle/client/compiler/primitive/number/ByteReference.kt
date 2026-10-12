package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.reference.PrimitiveInternal

public sealed class ByteReference :
    PrimitiveInternal<Byte, ByteReference>,
    NumberReference<ByteReference>,
    IntReferenceBase