package shuttle.client.compiler.references

import shuttle.client.primitives.Primitive
import kotlin.reflect.KProperty

public sealed interface ReadOnlyVariableProperty<P: Primitive<*>> {

    public operator fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): P
}

public sealed interface ReadWriteVariableProperty<P: Primitive<*>> : ReadOnlyVariableProperty<P> {

    public operator fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: P
    )
}