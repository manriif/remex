package shuttle.client.field

import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.client.compiler.reference.BuiltinType
import shuttle.codec.decode
import shuttle.session.decodeLeaf
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.transport.Reader
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

private fun <Export, Output> ExportAdapter<Export, Output>.decodeOutput(
    leaf: (ValueType<*>) -> Any?
): Output {
    val export = DecodingExporter<Export>(leaf).describe()
    return with(DecodedConverter) { convert(export) }
}

// Decodes the leaves of an export in the adapter order, then converts the export.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(reader: Reader): Output =
    decodeOutput { it.decode(reader) }

// Same, for leaves that carry their type: fault data and collected elements.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeLeaves(
    reader: Reader
): Output = decodeOutput { reader.decodeLeaf()?.value }

///////////////////////////////////////////////////////////////////////////
// Decoded values
///////////////////////////////////////////////////////////////////////////

// A decoded leaf, standing for any primitive of the export.
private class DecodedValue(val value: Any?) :
    BooleanPrimitive,
    BytePrimitive,
    ShortPrimitive,
    IntPrimitive,
    LongPrimitive,
    FloatPrimitive,
    DoublePrimitive,
    CharPrimitive,
    StringPrimitive,
    ByteArrayPrimitive,
    OptionalPrimitive<Nothing>

// Builds an export of decoded values, decoding each leaf in the adapter order.
private class DecodingExporter<Export>(private val leaf: (ValueType<*>) -> Any?) :
    Exporter<Export> {

    private fun decoded(type: ValueType<*>) = DecodedValue(leaf(type))

    private fun optional(type: BuiltinType<*, *>) = decoded(ValueType.nullable(type.valueType))

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T =
        adapter.run { DecodingExporter<T>(leaf).describe() }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun exportBoolean(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        decoded(BuiltinType.Boolean.valueType)

    override fun exportByte(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        decoded(BuiltinType.Byte.valueType)

    override fun exportShort(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        decoded(BuiltinType.Short.valueType)

    override fun exportInt(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        decoded(BuiltinType.Int.valueType)

    override fun exportLong(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        decoded(BuiltinType.Long.valueType)

    override fun exportFloat(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        decoded(BuiltinType.Float.valueType)

    override fun exportDouble(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        decoded(BuiltinType.Double.valueType)

    override fun exportChar(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        decoded(BuiltinType.Char.valueType)

    override fun exportString(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        decoded(BuiltinType.String.valueType)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayPrimitive>
    ): ByteArrayPrimitive = decoded(BuiltinType.ByteArray.valueType)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = optional(BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = optional(BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = optional(BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = optional(BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = optional(BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = optional(BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = optional(BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = optional(BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = optional(BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = optional(BuiltinType.ByteArray)
}

private object DecodedConverter : Converter {

    @Suppress("UNCHECKED_CAST")
    private fun <T> Primitive.decoded(): T = (this as DecodedValue).value as T

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O =
        adapter.run { convert(this@modelValue) }

    override val BooleanPrimitive.booleanValue: Boolean
        get() = decoded()

    override val BytePrimitive.byteValue: Byte
        get() = decoded()

    override val ShortPrimitive.shortValue: Short
        get() = decoded()

    override val IntPrimitive.intValue: Int
        get() = decoded()

    override val LongPrimitive.longValue: Long
        get() = decoded()

    override val FloatPrimitive.floatValue: Float
        get() = decoded()

    override val DoublePrimitive.doubleValue: Double
        get() = decoded()

    override val CharPrimitive.charValue: Char
        get() = decoded()

    override val StringPrimitive.stringValue: String
        get() = decoded()

    override val ByteArrayPrimitive.byteArrayValue: ByteArray
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override val OptionalPrimitive<BooleanPrimitive>.optionalBooleanValue: Boolean?
        get() = decoded()

    override val OptionalPrimitive<BytePrimitive>.optionalByteValue: Byte?
        get() = decoded()

    override val OptionalPrimitive<ShortPrimitive>.optionalShortValue: Short?
        get() = decoded()

    override val OptionalPrimitive<IntPrimitive>.optionalIntValue: Int?
        get() = decoded()

    override val OptionalPrimitive<LongPrimitive>.optionalLongValue: Long?
        get() = decoded()

    override val OptionalPrimitive<FloatPrimitive>.optionalFloatValue: Float?
        get() = decoded()

    override val OptionalPrimitive<DoublePrimitive>.optionalDoubleValue: Double?
        get() = decoded()

    override val OptionalPrimitive<CharPrimitive>.optionalCharValue: Char?
        get() = decoded()

    override val OptionalPrimitive<StringPrimitive>.optionalStringValue: String?
        get() = decoded()

    override val OptionalPrimitive<ByteArrayPrimitive>.optionalByteArrayValue: ByteArray?
        get() = decoded()
}
