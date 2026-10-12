package shuttle.client.dsl.reference

import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.Rangeable
import shuttle.client.dsl.reference.number.IntPromoting

public abstract class ByteReference internal constructor():
    NumberReference<Byte, ByteReference>(),
    Rangeable<IntReference, IntReferenceRange>,
    IntPromoting