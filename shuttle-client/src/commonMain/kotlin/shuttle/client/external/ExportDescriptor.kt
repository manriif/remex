package shuttle.client.external

import shuttle.client.compiler.references.Export
import kotlin.reflect.KProperty1

public fun interface ExportDescriptor<Exports> {

    public fun Scope<Exports>.describe(): Instantiator<Exports>

    public interface Scope<T> {

        public fun export(property: KProperty1<T, Boolean>): Export<Boolean>

        public fun export(property: KProperty1<T, Byte>): Export<Byte>

        public fun export(property: KProperty1<T, Short>): Export<Short>

        public fun export(property: KProperty1<T, Int>): Export<Int>

        public fun export(property: KProperty1<T, Long>): Export<Long>

        public fun export(property: KProperty1<T, Float>): Export<Float>

        public fun export(property: KProperty1<T, Double>): Export<Double>

        public fun export(property: KProperty1<T, ByteArray>): Export<ByteArray>

        public fun export(property: KProperty1<T, String>): Export<String>

        public fun export(property: KProperty1<T, String?>): Export<String?>
    }
}