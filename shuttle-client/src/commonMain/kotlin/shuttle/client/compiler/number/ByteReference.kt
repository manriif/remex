package shuttle.client.compiler.number

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class ByteReference :
    PrimitiveReference<ByteReference>,
    NumberReference<ByteReference>,
    IntReferenceBase