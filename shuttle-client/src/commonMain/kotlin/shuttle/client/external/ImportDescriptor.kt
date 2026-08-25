package shuttle.client.external

import kotlin.reflect.KProperty1

public fun interface ImportDescriptor<Imports> {

    public fun Scope<Imports>.describe()

    public interface Scope<Imports> {

        public fun import(property: KProperty1<Imports, Boolean>)

        public fun import(property: KProperty1<Imports, Byte>)

        public fun import(property: KProperty1<Imports, Short>)

        public fun import(property: KProperty1<Imports, Int>)

        public fun import(property: KProperty1<Imports, Long>)

        public fun import(property: KProperty1<Imports, Float>)

        public fun import(property: KProperty1<Imports, Double>)

        public fun import(property: KProperty1<Imports, ByteArray>)

        public fun import(property: KProperty1<Imports, String>)

        public fun import(property: KProperty1<Imports, String?>)
    }
}