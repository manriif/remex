@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
import shuttle.reference.IntReference

public interface CharOperations {

    public val CharReference.Code: IntReference
        get() = impl.Code

    public fun CharReference.Inc(): CharReference = impl.Inc()

    public operator fun CharReference.inc(): CharReference = Inc()

    public fun CharReference.Dec(): CharReference = impl.Dec()

    public operator fun CharReference.dec(): CharReference = Dec()

    public fun CharReference.Plus(other: IntReference): CharReference = impl.Plus(other)

    public operator fun CharReference.plus(other: IntReference): CharReference = Plus(other)

    public fun CharReference.Minus(other: CharReference): IntReference = impl.Minus(other)

    public operator fun CharReference.minus(other: CharReference): IntReference = Minus(other)

    public fun CharReference.Minus(other: IntReference): CharReference = impl.Minus(other)

    public operator fun CharReference.minus(other: IntReference): CharReference = Minus(other)

    public infix fun CharReference.LessThan(other: CharReference): BooleanReference =
        impl.LessThan(other)

    public infix fun CharReference.LessThanOrEqual(other: CharReference): BooleanReference =
        impl.LessThanOrEqual(other)

    public infix fun CharReference.GreaterThan(other: CharReference): BooleanReference =
        impl.GreaterThan(other)

    public infix fun CharReference.GreaterThanOrEqual(other: CharReference): BooleanReference =
        impl.GreaterThanOrEqual(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    public fun CharReference.RangeTo(other: CharReference): CharReferenceRange = impl.RangeTo(other)

    public operator fun CharReference.rangeTo(other: CharReference): CharReferenceRange =
        RangeTo(other)

    public fun CharReference.RangeUntil(other: CharReference): CharReferenceRange =
        impl.RangeUntil(other)

    public operator fun CharReference.rangeUntil(other: CharReference): CharReferenceRange =
        RangeUntil(other)

    public infix fun CharReference.DownTo(
        other: CharReference
    ): Progression<CharReference, IntReference> = impl.DownTo(other)
}
