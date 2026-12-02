package remex.client.adapter

import remex.annotation.RemexGeneratedApi
import remex.client.dsl.ExpressionScope
import remex.reference.ArrayReference

/**
 * Returns the array that a `vararg` parameter of a service function takes, holding [elements], like
 * in Kotlin. The generated functions call it.
 *
 * An empty array takes the type of its elements from [adapter]. Without [adapter], only the
 * function that the array is passed to reads its elements.
 */
@RemexGeneratedApi
public fun <E> ExpressionScope<*>.varargOf(
    elements: Array<out E>,
    adapter: ReferenceImportAdapter<*, E>? = null
): ArrayReference<E> = InBlock {
    when {
        elements.isNotEmpty() -> ArrayOf(elements.first(), *elements.copyOfRange(1, elements.size))
        adapter != null -> ArrayOf(adapter)
        else -> ArrayOf(ReferenceImportAdapter<Any?, E> { error(EMPTY_VARARG) })
    }
}

/**
 * Returns the array that the program holds, passed to a `vararg` parameter of a service function
 * like Kotlin's spread `*array`. The generated functions call it.
 */
@RemexGeneratedApi
@Suppress("UnusedReceiverParameter")
public fun <E> ExpressionScope<*>.varargOf(
    elements: ArrayReference<E>,
    adapter: ReferenceImportAdapter<*, E>? = null
): ArrayReference<E> = elements

private const val EMPTY_VARARG = "An empty vararg has no elements"
