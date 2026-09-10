package shuttle.client.imports

import shuttle.client.primitives.BooleanPrimitive
import shuttle.client.primitives.ByteArrayPrimitive
import shuttle.client.primitives.BytePrimitive
import shuttle.client.primitives.CharPrimitive
import shuttle.client.primitives.DoublePrimitive
import shuttle.client.primitives.FloatPrimitive
import shuttle.client.primitives.IntPrimitive
import shuttle.client.primitives.LongPrimitive
import shuttle.client.primitives.NullableStringPrimitive
import shuttle.client.primitives.ShortPrimitive
import shuttle.client.primitives.StringPrimitive
import shuttle.client.compiler.references.Reference
import kotlin.reflect.KProperty1

public fun interface ImportMapper<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        public fun <T> import(property: KProperty1<Input, T>): Reference.Input<T>

        public fun import(property: KProperty1<Input, Boolean>): Import<BooleanPrimitive>

        public fun import(property: KProperty1<Input, Byte>): Import<BytePrimitive>

        public fun import(property: KProperty1<Input, Short>): Import<ShortPrimitive>

        public fun import(property: KProperty1<Input, Int>): Import<IntPrimitive>

        public fun import(property: KProperty1<Input, Long>): Import<LongPrimitive>

        public fun import(property: KProperty1<Input, Float>): Import<FloatPrimitive>

        public fun import(property: KProperty1<Input, Double>): Import<DoublePrimitive>

        public fun import(property: KProperty1<Input, Char>): Import<CharPrimitive>

        public fun import(property: KProperty1<Input, String>): Import<StringPrimitive>

        public fun import(property: KProperty1<Input, String?>): Import<NullableStringPrimitive>

        public fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayPrimitive>
    }
}