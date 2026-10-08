package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class ByteReference :
    PrimitiveReference<Byte, ByteReference>,
    NumberReference<ByteReference>,
    IntReferenceBase