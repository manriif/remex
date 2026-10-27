@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.capability.Orderable
import shuttle.primitive.CharPrimitive

public abstract class CharReference internal constructor() :
    BuiltinReferenceInternal<CharReference>,
    CharPrimitive,
    Orderable<CharReference> {

    public abstract val Code: IntReference

    public abstract fun Inc(): CharReference

    public operator fun inc(): CharReference = Inc()

    public abstract fun Dec(): CharReference

    public operator fun dec(): CharReference = Dec()

    public abstract fun Plus(other: IntReference): CharReference

    public operator fun plus(other: IntReference): CharReference = Plus(other)

    public abstract fun Minus(other: CharReference): IntReference

    public operator fun minus(other: CharReference): IntReference = Minus(other)

    public abstract fun Minus(other: IntReference): CharReference

    public operator fun minus(other: IntReference): CharReference = Minus(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public abstract fun RangeTo(other: CharReference): CharReferenceRange

    public operator fun rangeTo(other: CharReference): CharReferenceRange = RangeTo(other)

    public abstract fun RangeUntil(other: CharReference): CharReferenceRange

    public operator fun rangeUntil(other: CharReference): CharReferenceRange = RangeUntil(other)

    public abstract infix fun DownTo(other: CharReference): Progression<CharReference, IntReference>

    final override fun toString(): String = referenceToString()
}
