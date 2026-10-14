package shuttle.client.adapter

import kotlin.jvm.JvmName
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.Reference
import kotlin.reflect.KProperty1

public interface ImportAdapter<Input, Import> {

    ///////////////////////////////////////////////////////////////////////////
    // Description
    ///////////////////////////////////////////////////////////////////////////

    public fun DescriptorScope<Import>.describe()

    public interface DescriptorScope<Import> {

        public fun property(property: KProperty1<Import, Reference<*>>)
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

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalBoolean")
        public fun import(property: KProperty1<Input, Boolean?>): OptionalReference<BooleanReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalByte")
        public fun import(property: KProperty1<Input, Byte?>): OptionalReference<ByteReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalShort")
        public fun import(property: KProperty1<Input, Short?>): OptionalReference<ShortReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalInt")
        public fun import(property: KProperty1<Input, Int?>): OptionalReference<IntReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalLong")
        public fun import(property: KProperty1<Input, Long?>): OptionalReference<LongReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalFloat")
        public fun import(property: KProperty1<Input, Float?>): OptionalReference<FloatReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalDouble")
        public fun import(property: KProperty1<Input, Double?>): OptionalReference<DoubleReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalChar")
        public fun import(property: KProperty1<Input, Char?>): OptionalReference<CharReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalString")
        public fun import(property: KProperty1<Input, String?>): OptionalReference<StringReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importOptionalByteArray")
        public fun import(property: KProperty1<Input, ByteArray?>): OptionalReference<ByteArrayReference>
    }
}