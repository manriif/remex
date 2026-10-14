@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.BitwiseOperable
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable

public abstract class IntReference internal constructor() :
    NumberReference<Int, IntReference>(),
    BitwiseOperable<IntReference>,
    IntRangeable,
    IntPromoting {

    public abstract fun ToChar(): CharReference
}
