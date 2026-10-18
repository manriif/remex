@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.BitwiseOperable
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.primitive.IntPrimitive

public abstract class IntReference internal constructor() :
    NumberReference<IntReference>(),
    IntPrimitive,
    BitwiseOperable<IntReference>,
    IntRangeable,
    IntPromoting {

    public abstract fun ToChar(): CharReference
}
