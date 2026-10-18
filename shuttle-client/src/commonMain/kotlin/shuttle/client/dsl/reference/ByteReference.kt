package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.primitive.BytePrimitive

public abstract class ByteReference internal constructor() :
    NumberReference<ByteReference>(),
    BytePrimitive,
    IntRangeable,
    IntPromoting