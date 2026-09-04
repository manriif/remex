package shuttle.client.imports

import kotlin.reflect.KProperty1

public fun interface Importer<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        public fun <T> import(property: KProperty1<Input, T>): Import.Resolvable<T>

        public fun import(property: KProperty1<Input, Boolean>): Import.Resolved<Boolean>

        public fun import(property: KProperty1<Input, Byte>): Import.Resolved<Byte>

        public fun import(property: KProperty1<Input, Short>): Import.Resolved<Short>

        public fun import(property: KProperty1<Input, Int>): Import.Resolved<Int>

        public fun import(property: KProperty1<Input, Long>): Import.Resolved<Long>

        public fun import(property: KProperty1<Input, Float>): Import.Resolved<Float>

        public fun import(property: KProperty1<Input, Double>): Import.Resolved<Double>

        public fun import(property: KProperty1<Input, Char>): Import.Resolved<Char>

        public fun import(property: KProperty1<Input, String>): Import.Resolved<String>

        public fun import(property: KProperty1<Input, String?>): Import.Resolved<String?>

        public fun import(property: KProperty1<Input, ByteArray>): Import.Resolved<ByteArray>
    }
}