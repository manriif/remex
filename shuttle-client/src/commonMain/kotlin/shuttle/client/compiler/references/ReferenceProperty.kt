package shuttle.client.compiler.references

import kotlin.reflect.KProperty

public sealed interface ReadOnlyVariableProperty<T> {

    public operator fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Reference.Readable<T>
}

public sealed interface ReadWriteVariableProperty<T> : ReadOnlyVariableProperty<T> {

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Reference.ReadWrite<T>

    public operator fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: Reference.Readable<T>
    )
}