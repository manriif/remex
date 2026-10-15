package shuttle.client.field

import kotlin.reflect.KProperty1

internal fun interface FieldGetter<Input, T> {

    fun get(input: Input): T

    fun <V> then(property: KProperty1<T, V>): FieldGetter<Input, V> =
        FieldGetter { input -> property.get(get(input)) }

    companion object {

        private object Self : FieldGetter<Any?, Any?> {

            override fun get(input: Any?): Any? = input

            override fun <V> then(property: KProperty1<Any?, V>): FieldGetter<Any?, V> =
                FieldGetter(property::get)
        }

        @Suppress("UNCHECKED_CAST")
        fun <Input> self(): FieldGetter<Input, Input> = Self as FieldGetter<Input, Input>
    }
}