package shuttle.client.compiler.number

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class ShortReference :
    PrimitiveReference<ShortReference>,
    NumberReference<ShortReference>,
    IntReferenceBase