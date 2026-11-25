package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.ComparatorKey

// Like Kotlin's Comparator, made with the comparator functions of the stdlib, like CompareBy. Its
// first key decides and the next ones break its ties. A selector or a comparison cannot return from
// the program, like a Kotlin lambda that is not inline.
public class ComparatorReference<in T> internal constructor(
    internal val keys: List<ComparatorKey<T>>
)
