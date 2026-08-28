package shuttle.client.external

import shuttle.client.compiler.references.Exportable
import kotlin.reflect.KProperty1

public fun interface ExportDescriptor<Exports> {

    public fun Scope<Exports>.describe(): Instantiator<Exports>

    public interface Scope<T> {

        public fun export(property: KProperty1<T, Boolean>): Exportable<Boolean>

        public fun export(property: KProperty1<T, Byte>): Exportable<Byte>

        public fun export(property: KProperty1<T, Short>): Exportable<Short>

        public fun export(property: KProperty1<T, Int>): Exportable<Int>

        public fun export(property: KProperty1<T, Long>): Exportable<Long>

        public fun export(property: KProperty1<T, Float>): Exportable<Float>

        public fun export(property: KProperty1<T, Double>): Exportable<Double>

        public fun export(property: KProperty1<T, ByteArray>): Exportable<ByteArray>

        public fun export(property: KProperty1<T, String>): Exportable<String>

        public fun export(property: KProperty1<T, String?>): Exportable<String?>
    }
}