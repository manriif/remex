@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.PairReferenceImpl
import remex.client.compiler.reference.TripleReferenceImpl
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.listOfElements
import remex.client.compiler.reference.textOf
import remex.reference.BooleanReference
import remex.reference.ListReference
import remex.reference.PairReference
import remex.reference.StringReference
import remex.reference.TripleReference

/**
 * The operations of pairs and triples, like Kotlin's `Pair` and `Triple`, which are equal when
 * every part is.
 *
 * ```kotlin
 * val range by Literal(1) To Literal(9)
 * val (low, high) = range
 * ```
 */
public interface TupleOperations {

    ///////////////////////////////////////////////////////////////////////////
    // Pair
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a pair of [first] and [second], like Kotlin's `Pair`.
     */
    public fun <A, B> Pair(first: A, second: B): PairReference<A, B> =
        PairReferenceImpl(first, second)

    /**
     * Creates a pair of this value and [that], like Kotlin's `to`, as in `Literal("a") To
     * Literal(1)`.
     */
    public infix fun <A, B> A.To(that: B): PairReference<A, B> = PairReferenceImpl(this, that)

    /**
     * The first part of the pair, like Kotlin's `first`.
     */
    public val <A, B> PairReference<A, B>.First: A
        get() = impl.first

    /**
     * The second part of the pair, like Kotlin's `second`.
     */
    public val <A, B> PairReference<A, B>.Second: B
        get() = impl.second

    /**
     * Returns the first part, as in `val (first, second) = pair`.
     */
    public operator fun <A, B> PairReference<A, B>.component1(): A = impl.first

    /**
     * Returns the second part, as in `val (first, second) = pair`.
     */
    public operator fun <A, B> PairReference<A, B>.component2(): B = impl.second

    /**
     * Returns the text of the pair, like Kotlin's `toString`, as in `(a, b)`.
     */
    public fun <A, B> PairReference<A, B>.ToString(): StringReference = textOf(impl)

    /**
     * Tells whether both parts equal those of [other], like Kotlin's `==`.
     */
    public infix fun <A, B> PairReference<A, B>.Equals(
        other: PairReference<A, B>
    ): BooleanReference = equalsOf(impl, other.impl)

    /**
     * Tells whether a part differs from the one of [other].
     */
    public infix fun <A, B> PairReference<A, B>.NotEquals(
        other: PairReference<A, B>
    ): BooleanReference = equalsOf(impl, other.impl).impl.Not()

    /**
     * Returns a list of both parts, like Kotlin's `toList`.
     */
    public fun <T> PairReference<T, T>.ToList(): ListReference<T> =
        listOfElements(impl.first, listOf(impl.second))

    ///////////////////////////////////////////////////////////////////////////
    // Triple
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a triple of [first], [second] and [third], like Kotlin's `Triple`.
     */
    public fun <A, B, C> Triple(first: A, second: B, third: C): TripleReference<A, B, C> =
        TripleReferenceImpl(first, second, third)

    /**
     * The first part of the triple, like Kotlin's `first`.
     */
    public val <A, B, C> TripleReference<A, B, C>.First: A
        get() = impl.first

    /**
     * The second part of the triple, like Kotlin's `second`.
     */
    public val <A, B, C> TripleReference<A, B, C>.Second: B
        get() = impl.second

    /**
     * The third part of the triple, like Kotlin's `third`.
     */
    public val <A, B, C> TripleReference<A, B, C>.Third: C
        get() = impl.third

    /**
     * Returns the first part, as in `val (first, second, third) = triple`.
     */
    public operator fun <A, B, C> TripleReference<A, B, C>.component1(): A = impl.first

    /**
     * Returns the second part, as in `val (first, second, third) = triple`.
     */
    public operator fun <A, B, C> TripleReference<A, B, C>.component2(): B = impl.second

    /**
     * Returns the third part, as in `val (first, second, third) = triple`.
     */
    public operator fun <A, B, C> TripleReference<A, B, C>.component3(): C = impl.third

    /**
     * Returns the text of the triple, like Kotlin's `toString`, as in `(a, b, c)`.
     */
    public fun <A, B, C> TripleReference<A, B, C>.ToString(): StringReference = textOf(impl)

    /**
     * Tells whether the three parts equal those of [other], like Kotlin's `==`.
     */
    public infix fun <A, B, C> TripleReference<A, B, C>.Equals(
        other: TripleReference<A, B, C>
    ): BooleanReference = equalsOf(impl, other.impl)

    /**
     * Tells whether a part differs from the one of [other].
     */
    public infix fun <A, B, C> TripleReference<A, B, C>.NotEquals(
        other: TripleReference<A, B, C>
    ): BooleanReference = equalsOf(impl, other.impl).impl.Not()

    /**
     * Returns a list of the three parts, like Kotlin's `toList`.
     */
    public fun <T> TripleReference<T, T, T>.ToList(): ListReference<T> =
        listOfElements(impl.first, listOf(impl.second, impl.third))
}
