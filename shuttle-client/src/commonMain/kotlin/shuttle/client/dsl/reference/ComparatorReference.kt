@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.reference.ComparableReference

// Like Kotlin's Comparator, made with CompareBy and the Then functions. It orders values by the
// keys its selectors give, the first key deciding and the next ones breaking its ties. A selector
// cannot return from the program, like a Kotlin lambda that is not inline.
public class ComparatorReference<in T> internal constructor(
    internal val keys: List<ComparatorKey<T>>
)

// A key of a comparator, in ascending order unless descending.
internal class ComparatorKey<in T>(
    val selector: BlockScope<*>.(value: T) -> ComparableReference<*>,
    val descending: Boolean
) {

    fun reversed(): ComparatorKey<T> = ComparatorKey(selector, !descending)
}

///////////////////////////////////////////////////////////////////////////
// Comparators
///////////////////////////////////////////////////////////////////////////

// Like Kotlin's compareBy: the first selector decides, the next ones break its ties.
public fun <T> CompareBy(
    vararg selectors: @BlockDsl BlockScope<*>.(value: T) -> ComparableReference<*>
): ComparatorReference<T> = ComparatorReference(
    selectors.map { ComparatorKey(it, descending = false) }
)

public fun <T> CompareBy(
    selector: @BlockDsl BlockScope<*>.(value: T) -> ComparableReference<*>
): ComparatorReference<T> = ComparatorReference(
    listOf(ComparatorKey(selector, descending = false))
)

public fun <T> CompareByDescending(
    selector: @BlockDsl BlockScope<*>.(value: T) -> ComparableReference<*>
): ComparatorReference<T> = ComparatorReference(
    listOf(ComparatorKey(selector, descending = true))
)

// Like Kotlin's naturalOrder and reverseOrder, for builtins.
public fun <T : ComparableReference<T>> NaturalOrder(): ComparatorReference<T> = CompareBy { it }

public fun <T : ComparableReference<T>> ReverseOrder(): ComparatorReference<T> =
    CompareByDescending { it }

///////////////////////////////////////////////////////////////////////////
// Combinations
///////////////////////////////////////////////////////////////////////////

public fun <T> ComparatorReference<T>.ThenBy(
    selector: @BlockDsl BlockScope<*>.(value: T) -> ComparableReference<*>
): ComparatorReference<T> = ComparatorReference(
    keys + ComparatorKey(selector, descending = false)
)

public fun <T> ComparatorReference<T>.ThenByDescending(
    selector: @BlockDsl BlockScope<*>.(value: T) -> ComparableReference<*>
): ComparatorReference<T> = ComparatorReference(
    keys + ComparatorKey(selector, descending = true)
)

// Breaks the ties of this comparator with the other one, like Kotlin's then.
public infix fun <T> ComparatorReference<T>.Then(
    comparator: ComparatorReference<T>
): ComparatorReference<T> = ComparatorReference(keys + comparator.keys)

public infix fun <T> ComparatorReference<T>.ThenDescending(
    comparator: ComparatorReference<T>
): ComparatorReference<T> = ComparatorReference(keys + comparator.Reversed().keys)

public fun <T> ComparatorReference<T>.Reversed(): ComparatorReference<T> =
    ComparatorReference(keys.map { it.reversed() })
