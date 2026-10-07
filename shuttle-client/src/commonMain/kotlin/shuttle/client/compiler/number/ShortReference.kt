package shuttle.client.compiler.number

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class ShortReference :
    PrimitiveReference<Short, ShortReference>,
    NumberReference<ShortReference>,
    IntReferenceBase