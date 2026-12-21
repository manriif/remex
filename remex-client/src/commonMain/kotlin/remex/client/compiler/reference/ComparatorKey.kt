package remex.client.compiler.reference

import remex.client.dsl.BlockScope
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.TypedReference

/**
 * A key of a comparator, in ascending order unless descending.
 */
internal sealed interface ComparatorKey<in T> {

    val descending: Boolean

    fun reversed(): ComparatorKey<T>

    /**
     * The values in the order of what the selector gives, a null key first.
     */
    class Selector<in T>(
        val selector: BlockScope<*>.(value: T) -> OptionalReference<TypedReference<Comparable<*>>>,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Selector(selector, !descending)
    }

    /**
     * The values in the order the comparison gives, negative when the first one comes first.
     */
    class Comparison<in T>(
        val comparison: BlockScope<*>.(a: T, b: T) -> IntReference,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Comparison(comparison, !descending)
    }
}
