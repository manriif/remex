package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.primitive.ShortPrimitive

public abstract class ShortReference internal constructor() :
    NumberReference<ShortReference>(),
    ShortPrimitive,
    IntRangeable,
    IntPromoting