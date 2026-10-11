package shuttle.client.compiler

import kotlin.reflect.KProperty

internal class LazyPropertyInitializer<V>(holder: Holder<V>) {

    private var holder: Holder<V>? = holder
    private var instance: V? = null

    fun getOrCreate(property: KProperty<*>): V = instance ?: run {
        checkNotNull(holder).create(property.name).also { value ->
            holder = null
            instance = value
        }
    }

    internal fun interface Holder<T> {

        fun create(name: String): T
    }
}