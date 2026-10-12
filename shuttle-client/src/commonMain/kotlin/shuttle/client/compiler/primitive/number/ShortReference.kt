package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.reference.PrimitiveInternal

public sealed class ShortReference :
    PrimitiveInternal<Short, ShortReference>,
    NumberReference<ShortReference>,
    IntReferenceBase