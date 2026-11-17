package shuttle.client.dsl.reference

import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference
import shuttle.reference.TypedReference

// Like Kotlin's Comparator, made with the comparator functions of the stdlib, like CompareBy. Its
// first key decides and the next ones break its ties. A selector or a comparison cannot return from
// the program, like a Kotlin lambda that is not inline.
public class ComparatorReference<in T> internal constructor(
    internal val keys: List<ComparatorKey<T>>
)

// A key of a comparator, in ascending order unless descending.
internal sealed interface ComparatorKey<in T> {

    val descending: Boolean

    fun reversed(): ComparatorKey<T>

    // The values in the order of what the selector gives, a null key first.
    class Selector<in T>(
        val selector: BlockScope<*>.(value: T) -> OptionalReference<TypedReference<Comparable<*>>>,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Selector(selector, !descending)
    }

    // The values in the order the comparison gives, negative when the first one comes first.
    class Comparison<in T>(
        val comparison: BlockScope<*>.(a: T, b: T) -> IntReference,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Comparison(comparison, !descending)
    }
}
