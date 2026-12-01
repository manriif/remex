package remex.client.field

import kotlin.reflect.KProperty1

internal fun interface FieldGetter<Input, T> {

    fun get(input: Input): T

    // Null below an absent nullable model, whose leaves are null too.
    @Suppress("UNCHECKED_CAST")
    fun <V> then(property: KProperty1<T, V>): FieldGetter<Input, V> =
        FieldGetter { get(it)?.let(property::get) as V }

    fun <V> map(transform: (T) -> V): FieldGetter<Input, V> =
        FieldGetter { transform(get(it)) }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        private object Self : FieldGetter<Any?, Any?> {

            override fun get(input: Any?): Any? = input

            @Suppress("UNCHECKED_CAST")
            override fun <V> then(property: KProperty1<Any?, V>): FieldGetter<Any?, V> =
                FieldGetter { it?.let(property::get) as V }
        }

        @Suppress("UNCHECKED_CAST")
        fun <Input> self(): FieldGetter<Input, Input> = Self as FieldGetter<Input, Input>
    }
}

/**
 * A part of the value, null below an absent nullable model like the value.
 */
@Suppress("UNCHECKED_CAST")
internal fun <Input, T, P> FieldGetter<Input, T>.part(read: (T & Any) -> P): FieldGetter<Input, P> =
    map { value -> value?.let(read) as P }
