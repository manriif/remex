package shuttle.client.adapter

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.PrimitiveReference
import kotlin.reflect.KProperty1

public interface ImportAdapter<Input, Import> {

    ///////////////////////////////////////////////////////////////////////////
    // Description
    ///////////////////////////////////////////////////////////////////////////

    public fun DescriptorScope<Import>.describe()

    public interface DescriptorScope<Import> {

        public fun property(property: KProperty1<Import, PrimitiveReference<*, *>>)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope<Input>.convert(): Import

    public interface ConverterScope<Input> {

        public fun import(property: KProperty1<Input, Boolean>): BooleanReference

        public fun import(property: KProperty1<Input, Byte>): ByteReference

        public fun import(property: KProperty1<Input, Short>): ShortReference

        public fun import(property: KProperty1<Input, Int>): IntReference

        public fun import(property: KProperty1<Input, Long>): LongReference

        public fun import(property: KProperty1<Input, Float>): FloatReference

        public fun import(property: KProperty1<Input, Double>): DoubleReference

        public fun import(property: KProperty1<Input, Char>): CharReference

        public fun import(property: KProperty1<Input, String>): StringReference

        public fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference
    }
}