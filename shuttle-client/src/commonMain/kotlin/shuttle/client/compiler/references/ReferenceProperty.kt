package shuttle.client.compiler.references

import kotlin.reflect.KProperty

public sealed interface ReadOnlyReferenceProperty<Imports, T> {

    public operator fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Reference.Exportable<Imports, T>
}

public sealed interface ReadWriteReferenceProperty<Imports, T> :
    ReadOnlyReferenceProperty<Imports, T> {

    public operator fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: Reference.Importable<Imports, T>
    )
}