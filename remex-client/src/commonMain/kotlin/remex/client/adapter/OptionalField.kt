package remex.client.adapter

import remex.annotation.RemexGeneratedApi
import remex.adapter.NullableTypeArgument
import remex.client.compiler.reference.absentOf
import remex.client.compiler.reference.nullableArgument
import remex.client.compiler.reference.optionalOf
import remex.client.dsl.literal.NullLiterals
import remex.reference.OptionalReference

/**
 * Gives [value] to a nullable field of a model in a program. A non-null value is present, and
 * `Null` takes the type that the [adapter] of the field gives. The generated constructors of the
 * models call it.
 */
@RemexGeneratedApi
@Suppress("UNCHECKED_CAST")
public fun <T> optionalField(value: OptionalReference<T>, adapter: Any): OptionalReference<T> =
    when {
        adapter === NullableTypeArgument -> nullableArgument(value) as OptionalReference<T>
        value is NullLiterals -> absentOf(adapter) as OptionalReference<T>
        else -> optionalOf(value)
    }
