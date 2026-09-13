package shuttle.client.imports

import shuttle.client.compiler.primitive.BooleanPrimitive
import shuttle.client.compiler.primitive.ByteArrayPrimitive
import shuttle.client.compiler.primitive.BytePrimitive
import shuttle.client.compiler.primitive.CharPrimitive
import shuttle.client.compiler.primitive.DoublePrimitive
import shuttle.client.compiler.primitive.FloatPrimitive
import shuttle.client.compiler.primitive.IntPrimitive
import shuttle.client.compiler.primitive.LongPrimitive
import shuttle.client.compiler.primitive.NullableStringPrimitive
import shuttle.client.compiler.primitive.ShortPrimitive
import shuttle.client.compiler.primitive.StringPrimitive
import shuttle.client.compiler.reference.Reference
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