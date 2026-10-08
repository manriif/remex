package shuttle.client.imports

import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.primitive.string.NullableStringReference
import kotlin.reflect.KProperty1

public fun interface ImportMapper<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        public fun <T> import(property: KProperty1<Input, T>): Reference.Input<T>

        public fun import(property: KProperty1<Input, Boolean>): Import<BooleanReference>

        public fun import(property: KProperty1<Input, Byte>): Import<shuttle.client.compiler.primitive.number.ByteReference>

        public fun import(property: KProperty1<Input, Short>): Import<shuttle.client.compiler.primitive.number.ShortReference>

        public fun import(property: KProperty1<Input, Int>): Import<shuttle.client.compiler.primitive.number.IntReference>

        public fun import(property: KProperty1<Input, Long>): Import<shuttle.client.compiler.primitive.number.LongReference>

        public fun import(property: KProperty1<Input, Float>): Import<shuttle.client.compiler.primitive.number.FloatReference>

        public fun import(property: KProperty1<Input, Double>): Import<shuttle.client.compiler.primitive.number.DoubleReference>

        public fun import(property: KProperty1<Input, Char>): Import<CharReference>

        public fun import(property: KProperty1<Input, String>): Import<StringReference>

        public fun import(property: KProperty1<Input, String?>): Import<NullableStringReference>

        public fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayReference>
    }
}