package shuttle.client.external

import shuttle.client.compiler.references.Reference
import kotlin.reflect.KProperty1

public fun interface ExportDescriptor<Exports> {

    public fun Scope<Exports>.describe(): Exporter<Exports>

    public interface Scope<T> {

        public fun export(property: KProperty1<T, Boolean>): Reference<Boolean>

        public fun export(property: KProperty1<T, Byte>): Reference<Byte>

        public fun export(property: KProperty1<T, Short>): Reference<Short>

        public fun export(property: KProperty1<T, Int>): Reference<Int>

        public fun export(property: KProperty1<T, Long>): Reference<Long>

        public fun export(property: KProperty1<T, Float>): Reference<Float>

        public fun export(property: KProperty1<T, Double>): Reference<Double>

        public fun export(property: KProperty1<T, ByteArray>): Reference<ByteArray>

        public fun export(property: KProperty1<T, String>): Reference<String>

        public fun export(property: KProperty1<T, String?>): Reference<String?>
    }
}