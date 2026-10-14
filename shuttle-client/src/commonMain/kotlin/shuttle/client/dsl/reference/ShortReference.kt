package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.IntPromoting

public abstract class ShortReference internal constructor() :
    NumberReference<Short, ShortReference>(),
    IntRangeable,
    IntPromoting
