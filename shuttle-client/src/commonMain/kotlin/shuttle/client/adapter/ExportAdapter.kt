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
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

public interface ExportAdapter<Export, Output> {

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
            adapter: ExportAdapter<T, *>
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
            adapter: ExportAdapter<E, *>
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
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope.convert(export: Export): Output

    public interface ConverterScope {

        public val <T : Any> PrimitiveReference<T, *>.value: T

        public val <T : Any, R : PrimitiveReference<T, R>> OptionalReference<R>.value: T?

        public fun <T, O> T.value(adapter: ExportAdapter<T, O>): O
    }
}