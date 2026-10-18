package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

public interface ReferenceExportAdapter<Export, Output> {

    ///////////////////////////////////////////////////////////////////////////
    // Description
    ///////////////////////////////////////////////////////////////////////////

    public fun DescriptorScope<Export>.describe(): Export

    public interface DescriptorScope<Export> {

        ///////////////////////////////////////////////////////////////////////////
        // Regular
        ///////////////////////////////////////////////////////////////////////////

        public fun <T> export(
            property: KProperty1<Export, T>,
            adapter: ReferenceExportAdapter<T, *>
        ): T

        public fun export(property: KProperty1<Export, BooleanReference>): BooleanReference

        public fun export(property: KProperty1<Export, ByteReference>): ByteReference

        public fun export(property: KProperty1<Export, ShortReference>): ShortReference

        public fun export(property: KProperty1<Export, IntReference>): IntReference

        public fun export(property: KProperty1<Export, LongReference>): LongReference

        public fun export(property: KProperty1<Export, FloatReference>): FloatReference

        public fun export(property: KProperty1<Export, DoubleReference>): DoubleReference

        public fun export(property: KProperty1<Export, CharReference>): CharReference

        public fun export(property: KProperty1<Export, StringReference>): StringReference

        public fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference

        ///////////////////////////////////////////////////////////////////////////
        // Optional
        ///////////////////////////////////////////////////////////////////////////

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalBoolean")
        public fun export(
            property: KProperty1<Export, OptionalReference<BooleanReference>>
        ): OptionalReference<BooleanReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalByte")
        public fun export(
            property: KProperty1<Export, OptionalReference<ByteReference>>
        ): OptionalReference<ByteReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalShort")
        public fun export(
            property: KProperty1<Export, OptionalReference<ShortReference>>
        ): OptionalReference<ShortReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalInt")
        public fun export(
            property: KProperty1<Export, OptionalReference<IntReference>>
        ): OptionalReference<IntReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalLong")
        public fun export(
            property: KProperty1<Export, OptionalReference<LongReference>>
        ): OptionalReference<LongReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalFloat")
        public fun export(
            property: KProperty1<Export, OptionalReference<FloatReference>>
        ): OptionalReference<FloatReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalDouble")
        public fun export(
            property: KProperty1<Export, OptionalReference<DoubleReference>>
        ): OptionalReference<DoubleReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalChar")
        public fun export(
            property: KProperty1<Export, OptionalReference<CharReference>>
        ): OptionalReference<CharReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalString")
        public fun export(
            property: KProperty1<Export, OptionalReference<StringReference>>
        ): OptionalReference<StringReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportOptionalByteArray")
        public fun export(
            property: KProperty1<Export, OptionalReference<ByteArrayReference>>
        ): OptionalReference<ByteArrayReference>

        ///////////////////////////////////////////////////////////////////////////
        // Flow
        ///////////////////////////////////////////////////////////////////////////

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlow")
        public fun <E> export(
            property: KProperty1<Export, FlowReference<E>>,
            adapter: ReferenceExportAdapter<E, *>
        ): FlowReference<E>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowBoolean")
        public fun export(
            property: KProperty1<Export, FlowReference<BooleanReference>>
        ): FlowReference<BooleanReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowByte")
        public fun export(
            property: KProperty1<Export, FlowReference<ByteReference>>
        ): FlowReference<ByteReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowShort")
        public fun export(
            property: KProperty1<Export, FlowReference<ShortReference>>
        ): FlowReference<ShortReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowInt")
        public fun export(
            property: KProperty1<Export, FlowReference<IntReference>>
        ): FlowReference<IntReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowLong")
        public fun export(
            property: KProperty1<Export, FlowReference<LongReference>>
        ): FlowReference<LongReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowFloat")
        public fun export(
            property: KProperty1<Export, FlowReference<FloatReference>>
        ): FlowReference<FloatReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowDouble")
        public fun export(
            property: KProperty1<Export, FlowReference<DoubleReference>>
        ): FlowReference<DoubleReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowChar")
        public fun export(
            property: KProperty1<Export, FlowReference<CharReference>>
        ): FlowReference<CharReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowString")
        public fun export(
            property: KProperty1<Export, FlowReference<StringReference>>
        ): FlowReference<StringReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowByteArray")
        public fun export(
            property: KProperty1<Export, FlowReference<ByteArrayReference>>
        ): FlowReference<ByteArrayReference>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalBoolean")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<BooleanReference>>>
        ): FlowReference<OptionalReference<BooleanReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalByte")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<ByteReference>>>
        ): FlowReference<OptionalReference<ByteReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalShort")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<ShortReference>>>
        ): FlowReference<OptionalReference<ShortReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalInt")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<IntReference>>>
        ): FlowReference<OptionalReference<IntReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalLong")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<LongReference>>>
        ): FlowReference<OptionalReference<LongReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalFloat")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<FloatReference>>>
        ): FlowReference<OptionalReference<FloatReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalDouble")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<DoubleReference>>>
        ): FlowReference<OptionalReference<DoubleReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalChar")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<CharReference>>>
        ): FlowReference<OptionalReference<CharReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalString")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<StringReference>>>
        ): FlowReference<OptionalReference<StringReference>>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("exportFlowOptionalByteArray")
        public fun export(
            property: KProperty1<Export, FlowReference<OptionalReference<ByteArrayReference>>>
        ): FlowReference<OptionalReference<ByteArrayReference>>
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope.convert(export: Export): Output

    public interface ConverterScope {

        ///////////////////////////////////////////////////////////////////////////
        // Regular
        ///////////////////////////////////////////////////////////////////////////

        public fun <T, O> T.value(adapter: ReferenceExportAdapter<T, O>): O

        public val BooleanReference.value: Boolean

        public val ByteReference.value: Byte

        public val ShortReference.value: Short

        public val IntReference.value: Int

        public val LongReference.value: Long

        public val FloatReference.value: Float

        public val DoubleReference.value: Double

        public val CharReference.value: Char

        public val StringReference.value: String

        public val ByteArrayReference.value: ByteArray

        ///////////////////////////////////////////////////////////////////////////
        // Optional
        ///////////////////////////////////////////////////////////////////////////

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalBooleanValue")
        public val OptionalReference<BooleanReference>.value: Boolean?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalByteValue")
        public val OptionalReference<ByteReference>.value: Byte?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalShortValue")
        public val OptionalReference<ShortReference>.value: Short?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalIntValue")
        public val OptionalReference<IntReference>.value: Int?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalLongValue")
        public val OptionalReference<LongReference>.value: Long?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalFloatValue")
        public val OptionalReference<FloatReference>.value: Float?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalDoubleValue")
        public val OptionalReference<DoubleReference>.value: Double?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalCharValue")
        public val OptionalReference<CharReference>.value: Char?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalStringValue")
        public val OptionalReference<StringReference>.value: String?

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("optionalByteArrayValue")
        public val OptionalReference<ByteArrayReference>.value: ByteArray?

        ///////////////////////////////////////////////////////////////////////////
        // Flow
        ///////////////////////////////////////////////////////////////////////////

        public fun <T: Any, O> FlowReference<T>.value(adapter: ReferenceExportAdapter<T, O>): Flow<O>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowBooleanValue")
        public val FlowReference<BooleanReference>.value: Flow<Boolean>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowByteValue")
        public val FlowReference<ByteReference>.value: Flow<Byte>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowShortValue")
        public val FlowReference<ShortReference>.value: Flow<Short>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowIntValue")
        public val FlowReference<IntReference>.value: Flow<Int>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowLongValue")
        public val FlowReference<LongReference>.value: Flow<Long>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowFloatValue")
        public val FlowReference<FloatReference>.value: Flow<Float>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowDoubleValue")
        public val FlowReference<DoubleReference>.value: Flow<Double>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowCharValue")
        public val FlowReference<CharReference>.value: Flow<Char>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowStringValue")
        public val FlowReference<StringReference>.value: Flow<String>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowByteArrayValue")
        public val FlowReference<ByteArrayReference>.value: Flow<ByteArray>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @JvmName("flowOptionalValue")
        public fun <T: Any, O> FlowReference<T?>.value(adapter: ReferenceExportAdapter<T, O>): Flow<O?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalBooleanValue")
        public val FlowReference<OptionalReference<BooleanReference>>.value: Flow<Boolean?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalByteValue")
        public val FlowReference<OptionalReference<ByteReference>>.value: Flow<Byte?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalShortValue")
        public val FlowReference<OptionalReference<ShortReference>>.value: Flow<Short?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalIntValue")
        public val FlowReference<OptionalReference<IntReference>>.value: Flow<Int?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalLongValue")
        public val FlowReference<OptionalReference<LongReference>>.value: Flow<Long?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalFloatValue")
        public val FlowReference<OptionalReference<FloatReference>>.value: Flow<Float?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalDoubleValue")
        public val FlowReference<OptionalReference<DoubleReference>>.value: Flow<Double?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalCharValue")
        public val FlowReference<OptionalReference<CharReference>>.value: Flow<Char?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalStringValue")
        public val FlowReference<OptionalReference<StringReference>>.value: Flow<String?>

        @Suppress("INAPPLICABLE_JVM_NAME")
        @get:JvmName("flowOptionalByteArrayValue")
        public val FlowReference<OptionalReference<ByteArrayReference>>.value: Flow<ByteArray?>
    }
}