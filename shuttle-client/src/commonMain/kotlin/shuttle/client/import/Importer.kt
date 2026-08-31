package shuttle.client.import

import kotlin.reflect.KProperty1

public fun interface Importer<Imports> {

    public fun Scope<Imports>.import()

    public interface Scope<Imports> {

        public fun declare(property: KProperty1<Imports, Boolean>)

        public fun declare(property: KProperty1<Imports, Byte>)

        public fun declare(property: KProperty1<Imports, Short>)

        public fun declare(property: KProperty1<Imports, Int>)

        public fun declare(property: KProperty1<Imports, Long>)

        public fun declare(property: KProperty1<Imports, Float>)

        public fun declare(property: KProperty1<Imports, Double>)

        public fun declare(property: KProperty1<Imports, ByteArray>)

        public fun declare(property: KProperty1<Imports, String>)

        public fun declare(property: KProperty1<Imports, String?>)
    }
}