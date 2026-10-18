package shuttle.adapters

import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.FlowCollectorPrimitive
import shuttle.primitive.FlowPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

public interface Exporter<Export> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> export(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T

    public fun export(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive

    public fun export(property: KProperty1<Export, BytePrimitive>): BytePrimitive

    public fun export(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive

    public fun export(property: KProperty1<Export, IntPrimitive>): IntPrimitive

    public fun export(property: KProperty1<Export, LongPrimitive>): LongPrimitive

    public fun export(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive

    public fun export(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive

    public fun export(property: KProperty1<Export, CharPrimitive>): CharPrimitive

    public fun export(property: KProperty1<Export, StringPrimitive>): StringPrimitive

    public fun export(property: KProperty1<Export, ByteArrayPrimitive>): ByteArrayPrimitive

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalBoolean")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByte")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalShort")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalInt")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalLong")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalFloat")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalDouble")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalChar")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalString")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByteArray")
    public fun export(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlow")
    public fun <E> export(
        property: KProperty1<Export, FlowPrimitive<E>>,
        adapter: ExportAdapter<E, *>
    ): FlowPrimitive<E>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowBoolean")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<BooleanPrimitive>>
    ): FlowPrimitive<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByte")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<BytePrimitive>>
    ): FlowPrimitive<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowShort")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<ShortPrimitive>>
    ): FlowPrimitive<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowInt")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<IntPrimitive>>
    ): FlowPrimitive<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowLong")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<LongPrimitive>>
    ): FlowPrimitive<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowFloat")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<FloatPrimitive>>
    ): FlowPrimitive<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowDouble")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<DoublePrimitive>>
    ): FlowPrimitive<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowChar")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<CharPrimitive>>
    ): FlowPrimitive<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowString")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<StringPrimitive>>
    ): FlowPrimitive<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByteArray")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<ByteArrayPrimitive>>
    ): FlowPrimitive<ByteArrayPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalBoolean")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<BooleanPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<BooleanPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByte")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<BytePrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<BytePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalShort")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<ShortPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<ShortPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalInt")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<IntPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<IntPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalLong")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<LongPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<LongPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalFloat")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<FloatPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<FloatPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalDouble")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<DoublePrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<DoublePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalChar")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<CharPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<CharPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalString")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<StringPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<StringPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByteArray")
    public fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollector")
    public fun <E> export(
        property: KProperty1<Export, FlowCollectorPrimitive<E>>,
        descriptor: Descriptor<E>
    ): FlowCollectorPrimitive<E>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorBoolean")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<BooleanPrimitive>>
    ): FlowCollectorPrimitive<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorByte")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<BytePrimitive>>
    ): FlowCollectorPrimitive<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorShort")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<ShortPrimitive>>
    ): FlowCollectorPrimitive<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorInt")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<IntPrimitive>>
    ): FlowCollectorPrimitive<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorLong")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<LongPrimitive>>
    ): FlowCollectorPrimitive<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorFloat")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<FloatPrimitive>>
    ): FlowCollectorPrimitive<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorDouble")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<DoublePrimitive>>
    ): FlowCollectorPrimitive<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorChar")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<CharPrimitive>>
    ): FlowCollectorPrimitive<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorString")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<StringPrimitive>>
    ): FlowCollectorPrimitive<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorByteArray")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<ByteArrayPrimitive>>
    ): FlowCollectorPrimitive<ByteArrayPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalBoolean")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<BooleanPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<BooleanPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalByte")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<BytePrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<BytePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalShort")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<ShortPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<ShortPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalInt")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<IntPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<IntPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalLong")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<LongPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<LongPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalFloat")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<FloatPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<FloatPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalDouble")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<DoublePrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<DoublePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalChar")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<CharPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<CharPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalString")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<StringPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<StringPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalByteArray")
    public fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<ByteArrayPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<ByteArrayPrimitive>>
}
