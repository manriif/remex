package shuttle.adapter

import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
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
}
