package remex.client.adapter

import remex.annotation.RemexGeneratedApi
import remex.adapter.NullableTypeArgument
import remex.client.compiler.reference.absentOf
import remex.client.compiler.reference.nullableArgument
import remex.client.compiler.reference.optionalOf
import remex.client.dsl.literal.NullLiterals
import remex.reference.OptionalReference

/**
 * A value given to a nullable field of a program twin, which holds an optional reference.
 * A non-null value is present, Null takes the shape the adapter of the field gives.
 */
@RemexGeneratedApi
@Suppress("UNCHECKED_CAST")
public fun <T> optionalField(value: OptionalReference<T>, adapter: Any): OptionalReference<T> =
    when {
        adapter === NullableTypeArgument -> nullableArgument(value) as OptionalReference<T>
        value is NullLiterals -> absentOf(adapter) as OptionalReference<T>
        else -> optionalOf(value)
    }
