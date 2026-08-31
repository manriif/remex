package shuttle.client.export

import kotlin.reflect.KProperty1

public fun interface Exporter<Exports> {

    public fun Scope<Exports>.export(): Exports

    public sealed interface Scope<T> {

        public fun declare(property: KProperty1<T, Boolean>): Export<Boolean>

        public fun declare(property: KProperty1<T, Byte>): Export<Byte>

        public fun declare(property: KProperty1<T, Short>): Export<Short>

        public fun declare(property: KProperty1<T, Int>): Export<Int>

        public fun declare(property: KProperty1<T, Long>): Export<Long>

        public fun declare(property: KProperty1<T, Float>): Export<Float>

        public fun declare(property: KProperty1<T, Double>): Export<Double>

        public fun declare(property: KProperty1<T, ByteArray>): Export<ByteArray>

        public fun declare(property: KProperty1<T, String>): Export<String>

        public fun declare(property: KProperty1<T, String?>): Export<String?>
    }
}