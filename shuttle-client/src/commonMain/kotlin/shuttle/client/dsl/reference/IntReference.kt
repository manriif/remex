@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.Rangeable
import shuttle.client.dsl.reference.number.BitwiseOperable
import shuttle.client.dsl.reference.number.IntPromoting

public abstract class IntReference internal constructor():
    NumberReference<Int, IntReference>(),
    BitwiseOperable<IntReference>,
    Rangeable<IntReference, IntReferenceRange>,
    IntPromoting {

    public abstract fun ToChar(): CharReference
}