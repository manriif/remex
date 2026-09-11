package shuttle.client.imports

import shuttle.client.compiler.primitives.BooleanPrimitive
import shuttle.client.compiler.primitives.ByteArrayPrimitive
import shuttle.client.compiler.primitives.BytePrimitive
import shuttle.client.compiler.primitives.CharPrimitive
import shuttle.client.compiler.primitives.DoublePrimitive
import shuttle.client.compiler.primitives.FloatPrimitive
import shuttle.client.compiler.primitives.IntPrimitive
import shuttle.client.compiler.primitives.LongPrimitive
import shuttle.client.compiler.primitives.NullableStringPrimitive
import shuttle.client.compiler.primitives.ShortPrimitive
import shuttle.client.compiler.primitives.StringPrimitive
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