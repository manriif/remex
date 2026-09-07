package shuttle.client.imports

import shuttle.client.compiler.references.Reference
import kotlin.reflect.KProperty1

public fun interface ImportMapper<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        public fun <T> import(property: KProperty1<Input, T>): Reference.Input<T>

        public fun import(property: KProperty1<Input, Boolean>): Import<Boolean>

        public fun import(property: KProperty1<Input, Byte>): Import<Byte>

        public fun import(property: KProperty1<Input, Short>): Import<Short>

        public fun import(property: KProperty1<Input, Int>): Import<Int>

        public fun import(property: KProperty1<Input, Long>): Import<Long>

        public fun import(property: KProperty1<Input, Float>): Import<Float>

        public fun import(property: KProperty1<Input, Double>): Import<Double>

        public fun import(property: KProperty1<Input, Char>): Import<Char>

        public fun import(property: KProperty1<Input, String>): Import<String>

        public fun import(property: KProperty1<Input, String?>): Import<String?>

        public fun import(property: KProperty1<Input, ByteArray>): Import<ByteArray>
    }
}