package shuttle.client.adapter

import kotlin.jvm.JvmName
import kotlinx.coroutines.flow.Flow
import shuttle.client.dsl.reference.FlowReference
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

        public fun <T> property(
            property: KProperty1<Import, T>,
            adapter: ImportAdapter<*, T>
        )

        public fun property(property: KProperty1<Import, Reference>)

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("flowProperty")
        public fun property(property: KProperty1<Import, FlowReference<*>>)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope<Input>.convert(): Import

    public interface ConverterScope<Input> {

        ///////////////////////////////////////////////////////////////////////////
        // Regular
        ///////////////////////////////////////////////////////////////////////////

        public fun <T: Any, I> import(
            property: KProperty1<Input, T>,
            adapter: ImportAdapter<T, I>
        ): I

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

        ///////////////////////////////////////////////////////////////////////////
        // Optional
        ///////////////////////////////////////////////////////////////////////////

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

        ///////////////////////////////////////////////////////////////////////////
        // Flow
        ///////////////////////////////////////////////////////////////////////////

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlow")
        public fun <T: Any, I> import(
            property: KProperty1<Input, Flow<T>>,
            adapter: ImportAdapter<T, I>
        ): FlowReference<I>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowBoolean")
        public fun import(property: KProperty1<Input, Flow<Boolean>>): FlowReference<BooleanReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowByte")
        public fun import(property: KProperty1<Input, Flow<Byte>>): FlowReference<ByteReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowShort")
        public fun import(property: KProperty1<Input, Flow<Short>>): FlowReference<ShortReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowInt")
        public fun import(property: KProperty1<Input, Flow<Int>>): FlowReference<IntReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowLong")
        public fun import(property: KProperty1<Input, Flow<Long>>): FlowReference<LongReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowFloat")
        public fun import(property: KProperty1<Input, Flow<Float>>): FlowReference<FloatReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowDouble")
        public fun import(property: KProperty1<Input, Flow<Double>>): FlowReference<DoubleReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowChar")
        public fun import(property: KProperty1<Input, Flow<Char>>): FlowReference<CharReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowString")
        public fun import(property: KProperty1<Input, Flow<String>>): FlowReference<StringReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowByteArray")
        public fun import(property: KProperty1<Input, Flow<ByteArray>>): FlowReference<ByteArrayReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalBoolean")
        public fun import(
            property: KProperty1<Input, Flow<Boolean?>>
        ): FlowReference<OptionalReference<BooleanReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalByte")
        public fun import(
            property: KProperty1<Input, Flow<Byte?>>
        ): FlowReference<OptionalReference<ByteReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalShort")
        public fun import(
            property: KProperty1<Input, Flow<Short?>>
        ): FlowReference<OptionalReference<ShortReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalInt")
        public fun import(
            property: KProperty1<Input, Flow<Int?>>
        ): FlowReference<OptionalReference<IntReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalLong")
        public fun import(
            property: KProperty1<Input, Flow<Long?>>
        ): FlowReference<OptionalReference<LongReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalFloat")
        public fun import(
            property: KProperty1<Input, Flow<Float?>>
        ): FlowReference<OptionalReference<FloatReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalDouble")
        public fun import(
            property: KProperty1<Input, Flow<Double?>>
        ): FlowReference<OptionalReference<DoubleReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalChar")
        public fun import(
            property: KProperty1<Input, Flow<Char?>>
        ): FlowReference<OptionalReference<CharReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalString")
        public fun import(
            property: KProperty1<Input, Flow<String?>>
        ): FlowReference<OptionalReference<StringReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("importFlowOptionalByteArray")
        public fun import(
            property: KProperty1<Input, Flow<ByteArray?>>
        ): FlowReference<OptionalReference<ByteArrayReference>>
    }
}