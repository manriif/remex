package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable

public abstract class ShortReference internal constructor() :
    NumberReference<ShortReference>(),
    IntRangeable,
    IntPromoting