package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable

public abstract class ByteReference internal constructor() :
    NumberReference<Byte, ByteReference>(),
    IntRangeable,
    IntPromoting