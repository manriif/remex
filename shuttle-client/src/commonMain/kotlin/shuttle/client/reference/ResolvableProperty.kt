package shuttle.client.reference

import shuttle.client.helpers.NamedInstance
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Base for all reference properties.
 */
internal abstract class ReadOnlyResolvableProperty<T, V : Resolvable<T>>(
    holder: NamedInstance.Holder<V>
) : ReadOnlyProperty<Any?, Reference.Resolvable<T>> {

    protected val instance = NamedInstance(holder)

    protected fun read(property: KProperty<*>): V = instance.getOrCreate(property)
}

/**
 * Base for all writable reference properties.
 */
internal abstract class ReadWriteResolvableProperty<T, V : Resolvable<T>>(
    holder: NamedInstance.Holder<V>
) : ReadWriteProperty<Any?, Reference.Resolvable<T>>,
    ReadOnlyResolvableProperty<T, V>(holder) {

    protected fun write(
        property: KProperty<*>,
        value: Reference<T>
    ) {

    }
}