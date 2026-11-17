package shuttle.client.adapter

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.dsl.BlockScope
import shuttle.reference.ArrayReference

// The array a vararg parameter takes, holding the elements given, like Kotlin's. An empty one takes
// the type of its elements from the adapter. Without one, only the function it is passed to reads
// its elements.
@ShuttleGeneratedApi
public fun <E> BlockScope<*>.varargOf(
    elements: Array<out E>,
    adapter: ReferenceImportAdapter<*, E>? = null
): ArrayReference<E> = when {
    elements.isNotEmpty() -> ArrayOf(elements.first(), *elements.copyOfRange(1, elements.size))
    adapter != null -> ArrayOf(adapter)
    else -> ArrayOf(ReferenceImportAdapter<Any?, E> { error("An empty vararg has no elements") })
}
