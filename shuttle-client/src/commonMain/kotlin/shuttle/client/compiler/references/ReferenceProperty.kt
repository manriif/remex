package shuttle.client.compiler.references

import kotlin.reflect.KProperty

public sealed interface ReferenceProperty<Imports, T> {

    public sealed interface Local<Imports, T> : ReferenceProperty<Imports, T> {

        public operator fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Exportable<Imports, T>

        public operator fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Exportable<Imports, T>
        )
    }

    public sealed interface Imported<Imports, T> : ReferenceProperty<Imports, T> {

        public operator fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Exportable<Imports, T>
    }
}