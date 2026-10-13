package shuttle.client.dsl.reference

import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.Rangeable
import shuttle.client.dsl.reference.capability.IntPromoting

public abstract class ShortReference internal constructor() :
    NumberReference<Short, ShortReference>(),
    Rangeable<IntReference, IntReferenceRange>,
    IntPromoting