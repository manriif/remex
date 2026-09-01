package shuttle.client.import

import kotlin.reflect.KProperty1

public fun interface Importer<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        @IgnorableReturnValue
        public fun <T> import(property: KProperty1<Input, T>): Import.Resolvable<T>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Boolean>): Import.Resolved<Boolean>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Byte>): Import.Resolved<Byte>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Short>): Import.Resolved<Short>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Int>): Import.Resolved<Int>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Long>): Import.Resolved<Long>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Float>): Import.Resolved<Float>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Double>): Import.Resolved<Double>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, Char>): Import.Resolved<Char>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, String>): Import.Resolved<String>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, String?>): Import.Resolved<String?>

        @IgnorableReturnValue
        public fun import(property: KProperty1<Input, ByteArray>): Import.Resolved<ByteArray>
    }
}