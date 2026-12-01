package remex.client.field

import remex.internal.value.ValueType

/**
 * Below a nullable model every leaf is nullable, absent with the model.
 */
internal fun ValueType<*>.orNullable(): ValueType<*> = when (this) {
    is ValueType.NonNullable<*> -> ValueType.nullable(this)
    is ValueType.OfNullable<*> -> this
}

internal val NullableBoolean: ValueType<Boolean?> = ValueType.nullable(ValueType.OfBoolean)
