package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.IntPromoting

public abstract class ByteReference internal constructor():
    NumberReference<Byte, ByteReference>(),
    IntRangeable,
    IntPromoting