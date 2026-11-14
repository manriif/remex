package shuttle.adapter

import kotlin.reflect.KProperty1

/**
 * Returns the receiver itself.
 * `Model::self` lets the adapter scopes take the model as its own leaf.
 */
public val <T> T.self: T
    get() = this

// The value itself, for a type parameter that has no property reference of its own.
@Suppress("UNCHECKED_CAST")
internal fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
