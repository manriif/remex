package shuttle.client.adapter

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.adapter.NullableTypeArgument
import shuttle.client.compiler.reference.absentOf
import shuttle.client.compiler.reference.nullableArgument
import shuttle.client.compiler.reference.optionalOf
import shuttle.client.dsl.literal.NullLiterals
import shuttle.reference.OptionalReference

// A value given to a nullable field of a program twin, which holds an optional reference.
// A non-null value is present, Null takes the shape the adapter of the field gives.
@ShuttleGeneratedApi
@Suppress("UNCHECKED_CAST")
public fun <T> optionalField(value: OptionalReference<T>, adapter: Any): OptionalReference<T> =
    when {
        adapter === NullableTypeArgument -> nullableArgument(value) as OptionalReference<T>
        value is NullLiterals -> absentOf(adapter) as OptionalReference<T>
        else -> optionalOf(value)
    }
