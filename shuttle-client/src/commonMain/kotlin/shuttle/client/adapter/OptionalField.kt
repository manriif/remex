package shuttle.client.adapter

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.reference.absentOf
import shuttle.client.compiler.reference.optionalOf
import shuttle.client.compiler.reference.reference
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.dsl.reference.OptionalReference
import shuttle.primitive.OptionalPrimitive

// A value given to a nullable field of a program twin, which holds an optional reference.
// A non-null value is present, Null takes the shape the adapter of the field gives.
@ShuttleGeneratedApi
@Suppress("UNCHECKED_CAST")
public fun <T> optionalField(value: OptionalPrimitive<T>, adapter: Any): OptionalReference<T> =
    when (value) {
        is NullLiterals -> absentOf(adapter) as OptionalReference<T>
        else -> optionalOf(value.reference) as OptionalReference<T>
    }
