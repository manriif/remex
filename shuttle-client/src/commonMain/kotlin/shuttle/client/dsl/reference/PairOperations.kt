@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.client.compiler.reference.TripleReferenceImpl
import shuttle.client.compiler.reference.equalsOf
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.listOfElements
import shuttle.client.compiler.reference.textOf
import shuttle.reference.BooleanReference
import shuttle.reference.ListReference
import shuttle.reference.PairReference
import shuttle.reference.StringReference
import shuttle.reference.TripleReference

// A pair or a triple of values, like Kotlin's Pair and Triple. Equal when every part is.
public interface PairOperations {

    ///////////////////////////////////////////////////////////////////////////
    // Pair
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's Pair constructor.
    public fun <A, B> Pair(first: A, second: B): PairReference<A, B> =
        PairReferenceImpl(first, second)

    // Like Kotlin's to.
    public infix fun <A, B> A.To(that: B): PairReference<A, B> = PairReferenceImpl(this, that)

    public val <A, B> PairReference<A, B>.First: A
        get() = impl.first

    public val <A, B> PairReference<A, B>.Second: B
        get() = impl.second

    public operator fun <A, B> PairReference<A, B>.component1(): A = impl.first

    public operator fun <A, B> PairReference<A, B>.component2(): B = impl.second

    // Like Kotlin's toString: (a, b).
    public fun <A, B> PairReference<A, B>.ToString(): StringReference = textOf(impl)

    public infix fun <A, B> PairReference<A, B>.Equals(
        other: PairReference<A, B>
    ): BooleanReference = equalsOf(impl, other.impl)

    public infix fun <A, B> PairReference<A, B>.NotEquals(
        other: PairReference<A, B>
    ): BooleanReference = equalsOf(impl, other.impl).impl.Not()

    public fun <T> PairReference<T, T>.ToList(): ListReference<T> =
        listOfElements(impl.first, listOf(impl.second))

    ///////////////////////////////////////////////////////////////////////////
    // Triple
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's Triple constructor.
    public fun <A, B, C> Triple(first: A, second: B, third: C): TripleReference<A, B, C> =
        TripleReferenceImpl(first, second, third)

    public val <A, B, C> TripleReference<A, B, C>.First: A
        get() = impl.first

    public val <A, B, C> TripleReference<A, B, C>.Second: B
        get() = impl.second

    public val <A, B, C> TripleReference<A, B, C>.Third: C
        get() = impl.third

    public operator fun <A, B, C> TripleReference<A, B, C>.component1(): A = impl.first

    public operator fun <A, B, C> TripleReference<A, B, C>.component2(): B = impl.second

    public operator fun <A, B, C> TripleReference<A, B, C>.component3(): C = impl.third

    // Like Kotlin's toString: (a, b, c).
    public fun <A, B, C> TripleReference<A, B, C>.ToString(): StringReference = textOf(impl)

    public infix fun <A, B, C> TripleReference<A, B, C>.Equals(
        other: TripleReference<A, B, C>
    ): BooleanReference = equalsOf(impl, other.impl)

    public infix fun <A, B, C> TripleReference<A, B, C>.NotEquals(
        other: TripleReference<A, B, C>
    ): BooleanReference = equalsOf(impl, other.impl).impl.Not()

    public fun <T> TripleReference<T, T, T>.ToList(): ListReference<T> =
        listOfElements(impl.first, listOf(impl.second, impl.third))
}
