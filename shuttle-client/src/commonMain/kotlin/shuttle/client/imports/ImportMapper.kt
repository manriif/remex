package shuttle.client.imports

import shuttle.client.compiler.reference.BooleanReference
import shuttle.client.compiler.reference.ByteArrayReference
import shuttle.client.compiler.reference.ByteReference
import shuttle.client.compiler.reference.CharReference
import shuttle.client.compiler.reference.DoubleReference
import shuttle.client.compiler.reference.FloatReference
import shuttle.client.compiler.reference.IntReference
import shuttle.client.compiler.reference.LongReference
import shuttle.client.compiler.reference.NullableStringReference
import shuttle.client.compiler.reference.ShortReference
import shuttle.client.compiler.reference.StringReference
import shuttle.client.compiler.reference.Reference
import kotlin.reflect.KProperty1

public fun interface ImportMapper<Input, Import> {

    public fun Scope<Input>.import(): Import

    public interface Scope<Input> {

        public fun <T> import(property: KProperty1<Input, T>): Reference.Input<T>

        public fun import(property: KProperty1<Input, Boolean>): Import<BooleanReference>

        public fun import(property: KProperty1<Input, Byte>): Import<ByteReference>

        public fun import(property: KProperty1<Input, Short>): Import<ShortReference>

        public fun import(property: KProperty1<Input, Int>): Import<IntReference>

        public fun import(property: KProperty1<Input, Long>): Import<LongReference>

        public fun import(property: KProperty1<Input, Float>): Import<FloatReference>

        public fun import(property: KProperty1<Input, Double>): Import<DoubleReference>

        public fun import(property: KProperty1<Input, Char>): Import<CharReference>

        public fun import(property: KProperty1<Input, String>): Import<StringReference>

        public fun import(property: KProperty1<Input, String?>): Import<NullableStringReference>

        public fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayReference>
    }
}