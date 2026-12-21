package remex.client.adapter

import remex.adapter.Adapter
import remex.adapter.Twin
import remex.annotation.RemexGeneratedApi
import remex.client.compiler.reference.optionalOf
import remex.client.compiler.reference.shapedFields
import remex.client.compiler.reference.typedBy
import remex.reference.OptionalReference

/**
 * Gives each nullable field of a [twin] that a program builds the type of its field. `Null` takes
 * the shape of the field, and a value that is not null is present. A defaulted nullable field
 * left out with `Null` stays apart from one given as null. The generated factories of the models
 * call it.
 */
@RemexGeneratedApi
public fun <R : Twin<R>> shaped(twin: R): R = twin.shapedFields()

/**
 * Gives a nullable [value] the type that the [adapter] adapts, so that `Null` takes its shape. The
 * generated inline functions call it for a nullable builtin.
 */
@RemexGeneratedApi
public fun <T> typed(
    value: OptionalReference<T>,
    adapter: Adapter<*, OptionalReference<T>>
): OptionalReference<T> = optionalOf(value.typedBy(adapter))
