package remex.client.dsl.reference

import remex.client.compiler.reference.ComparatorKey

/**
 * An order of values, like a Kotlin `Comparator`, which the comparator functions of the stdlib
 * create, like `CompareBy`.
 *
 * Its first key decides, and the next ones break its ties. A selector cannot return from the
 * program, like the lambda of a Kotlin function that is not inline.
 *
 * ```kotlin
 * val sorted by notes.SortedWith(CompareBy({ it.Title }, { it.Updated }))
 * ```
 *
 * @param T the type of the values
 */
public class ComparatorReference<in T> internal constructor(
    internal val keys: List<ComparatorKey<T>>
)
