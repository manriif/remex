package shuttle.client.compiler.variables

import kotlin.reflect.KProperty

public sealed interface ReadOnlyVariableProperty<T> {

    public operator fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Variable.Loadable<T>
}

public sealed interface ReadWriteVariableProperty<T> : ReadOnlyVariableProperty<T> {

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Variable.Storable<T>

    public operator fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: Variable.Resolved<T>
    )
}