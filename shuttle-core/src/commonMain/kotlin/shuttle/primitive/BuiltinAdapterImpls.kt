package shuttle.primitive

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.adapter.self

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanAdapter : BuiltinAdapter<Boolean, BooleanPrimitive> {

    override fun Importer<Boolean>.create(): BooleanPrimitive = importBoolean(Boolean::self)

    override fun DescriptorScope<BooleanPrimitive>.describe() {
        property(BooleanPrimitive::self)
    }

    override fun Exporter<BooleanPrimitive>.describe(): BooleanPrimitive =
        exportBoolean(BooleanPrimitive::self)

    override fun Converter.convert(export: BooleanPrimitive): Boolean = export.booleanValue
}

internal object NullableBooleanAdapter :
    TransferAdapter<Boolean?, OptionalPrimitive<BooleanPrimitive>> {

    override fun Importer<Boolean?>.create(): OptionalPrimitive<BooleanPrimitive> =
        importOptionalBoolean(Boolean?::self)

    override fun DescriptorScope<OptionalPrimitive<BooleanPrimitive>>.describe() {
        property(OptionalPrimitive<BooleanPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<BooleanPrimitive>>.describe():
        OptionalPrimitive<BooleanPrimitive> = exportOptionalBoolean(
            OptionalPrimitive<BooleanPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<BooleanPrimitive>): Boolean? =
        export.optionalBooleanValue
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteAdapter : BuiltinAdapter<Byte, BytePrimitive> {

    override fun Importer<Byte>.create(): BytePrimitive = importByte(Byte::self)

    override fun DescriptorScope<BytePrimitive>.describe() {
        property(BytePrimitive::self)
    }

    override fun Exporter<BytePrimitive>.describe(): BytePrimitive = exportByte(BytePrimitive::self)

    override fun Converter.convert(export: BytePrimitive): Byte = export.byteValue
}

internal object NullableByteAdapter : TransferAdapter<Byte?, OptionalPrimitive<BytePrimitive>> {

    override fun Importer<Byte?>.create(): OptionalPrimitive<BytePrimitive> =
        importOptionalByte(Byte?::self)

    override fun DescriptorScope<OptionalPrimitive<BytePrimitive>>.describe() {
        property(OptionalPrimitive<BytePrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<BytePrimitive>>.describe():
        OptionalPrimitive<BytePrimitive> = exportOptionalByte(
            OptionalPrimitive<BytePrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<BytePrimitive>): Byte? =
        export.optionalByteValue
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortAdapter : BuiltinAdapter<Short, ShortPrimitive> {

    override fun Importer<Short>.create(): ShortPrimitive = importShort(Short::self)

    override fun DescriptorScope<ShortPrimitive>.describe() {
        property(ShortPrimitive::self)
    }

    override fun Exporter<ShortPrimitive>.describe(): ShortPrimitive =
        exportShort(ShortPrimitive::self)

    override fun Converter.convert(export: ShortPrimitive): Short = export.shortValue
}

internal object NullableShortAdapter : TransferAdapter<Short?, OptionalPrimitive<ShortPrimitive>> {

    override fun Importer<Short?>.create(): OptionalPrimitive<ShortPrimitive> =
        importOptionalShort(Short?::self)

    override fun DescriptorScope<OptionalPrimitive<ShortPrimitive>>.describe() {
        property(OptionalPrimitive<ShortPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<ShortPrimitive>>.describe():
        OptionalPrimitive<ShortPrimitive> = exportOptionalShort(
            OptionalPrimitive<ShortPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<ShortPrimitive>): Short? =
        export.optionalShortValue
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntAdapter : BuiltinAdapter<Int, IntPrimitive> {

    override fun Importer<Int>.create(): IntPrimitive = importInt(Int::self)

    override fun DescriptorScope<IntPrimitive>.describe() {
        property(IntPrimitive::self)
    }

    override fun Exporter<IntPrimitive>.describe(): IntPrimitive = exportInt(IntPrimitive::self)

    override fun Converter.convert(export: IntPrimitive): Int = export.intValue
}

internal object NullableIntAdapter : TransferAdapter<Int?, OptionalPrimitive<IntPrimitive>> {

    override fun Importer<Int?>.create(): OptionalPrimitive<IntPrimitive> =
        importOptionalInt(Int?::self)

    override fun DescriptorScope<OptionalPrimitive<IntPrimitive>>.describe() {
        property(OptionalPrimitive<IntPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<IntPrimitive>>.describe():
        OptionalPrimitive<IntPrimitive> = exportOptionalInt(OptionalPrimitive<IntPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<IntPrimitive>): Int? =
        export.optionalIntValue
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongAdapter : BuiltinAdapter<Long, LongPrimitive> {

    override fun Importer<Long>.create(): LongPrimitive = importLong(Long::self)

    override fun DescriptorScope<LongPrimitive>.describe() {
        property(LongPrimitive::self)
    }

    override fun Exporter<LongPrimitive>.describe(): LongPrimitive = exportLong(LongPrimitive::self)

    override fun Converter.convert(export: LongPrimitive): Long = export.longValue
}

internal object NullableLongAdapter : TransferAdapter<Long?, OptionalPrimitive<LongPrimitive>> {

    override fun Importer<Long?>.create(): OptionalPrimitive<LongPrimitive> =
        importOptionalLong(Long?::self)

    override fun DescriptorScope<OptionalPrimitive<LongPrimitive>>.describe() {
        property(OptionalPrimitive<LongPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<LongPrimitive>>.describe():
        OptionalPrimitive<LongPrimitive> = exportOptionalLong(
            OptionalPrimitive<LongPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<LongPrimitive>): Long? =
        export.optionalLongValue
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatAdapter : BuiltinAdapter<Float, FloatPrimitive> {

    override fun Importer<Float>.create(): FloatPrimitive = importFloat(Float::self)

    override fun DescriptorScope<FloatPrimitive>.describe() {
        property(FloatPrimitive::self)
    }

    override fun Exporter<FloatPrimitive>.describe(): FloatPrimitive =
        exportFloat(FloatPrimitive::self)

    override fun Converter.convert(export: FloatPrimitive): Float = export.floatValue
}

internal object NullableFloatAdapter : TransferAdapter<Float?, OptionalPrimitive<FloatPrimitive>> {

    override fun Importer<Float?>.create(): OptionalPrimitive<FloatPrimitive> =
        importOptionalFloat(Float?::self)

    override fun DescriptorScope<OptionalPrimitive<FloatPrimitive>>.describe() {
        property(OptionalPrimitive<FloatPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<FloatPrimitive>>.describe():
        OptionalPrimitive<FloatPrimitive> = exportOptionalFloat(
            OptionalPrimitive<FloatPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<FloatPrimitive>): Float? =
        export.optionalFloatValue
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleAdapter : BuiltinAdapter<Double, DoublePrimitive> {

    override fun Importer<Double>.create(): DoublePrimitive = importDouble(Double::self)

    override fun DescriptorScope<DoublePrimitive>.describe() {
        property(DoublePrimitive::self)
    }

    override fun Exporter<DoublePrimitive>.describe(): DoublePrimitive =
        exportDouble(DoublePrimitive::self)

    override fun Converter.convert(export: DoublePrimitive): Double = export.doubleValue
}

internal object NullableDoubleAdapter :
    TransferAdapter<Double?, OptionalPrimitive<DoublePrimitive>> {

    override fun Importer<Double?>.create(): OptionalPrimitive<DoublePrimitive> =
        importOptionalDouble(Double?::self)

    override fun DescriptorScope<OptionalPrimitive<DoublePrimitive>>.describe() {
        property(OptionalPrimitive<DoublePrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<DoublePrimitive>>.describe():
        OptionalPrimitive<DoublePrimitive> = exportOptionalDouble(
            OptionalPrimitive<DoublePrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<DoublePrimitive>): Double? =
        export.optionalDoubleValue
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharAdapter : BuiltinAdapter<Char, CharPrimitive> {

    override fun Importer<Char>.create(): CharPrimitive = importChar(Char::self)

    override fun DescriptorScope<CharPrimitive>.describe() {
        property(CharPrimitive::self)
    }

    override fun Exporter<CharPrimitive>.describe(): CharPrimitive = exportChar(CharPrimitive::self)

    override fun Converter.convert(export: CharPrimitive): Char = export.charValue
}

internal object NullableCharAdapter : TransferAdapter<Char?, OptionalPrimitive<CharPrimitive>> {

    override fun Importer<Char?>.create(): OptionalPrimitive<CharPrimitive> =
        importOptionalChar(Char?::self)

    override fun DescriptorScope<OptionalPrimitive<CharPrimitive>>.describe() {
        property(OptionalPrimitive<CharPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<CharPrimitive>>.describe():
        OptionalPrimitive<CharPrimitive> = exportOptionalChar(
            OptionalPrimitive<CharPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<CharPrimitive>): Char? =
        export.optionalCharValue
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringAdapter : BuiltinAdapter<String, StringPrimitive> {

    override fun Importer<String>.create(): StringPrimitive = importString(String::self)

    override fun DescriptorScope<StringPrimitive>.describe() {
        property(StringPrimitive::self)
    }

    override fun Exporter<StringPrimitive>.describe(): StringPrimitive =
        exportString(StringPrimitive::self)

    override fun Converter.convert(export: StringPrimitive): String = export.stringValue
}

internal object NullableStringAdapter :
    TransferAdapter<String?, OptionalPrimitive<StringPrimitive>> {

    override fun Importer<String?>.create(): OptionalPrimitive<StringPrimitive> =
        importOptionalString(String?::self)

    override fun DescriptorScope<OptionalPrimitive<StringPrimitive>>.describe() {
        property(OptionalPrimitive<StringPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<StringPrimitive>>.describe():
        OptionalPrimitive<StringPrimitive> = exportOptionalString(
            OptionalPrimitive<StringPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<StringPrimitive>): String? =
        export.optionalStringValue
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayAdapter : BuiltinAdapter<ByteArray, ByteArrayPrimitive> {

    override fun Importer<ByteArray>.create(): ByteArrayPrimitive = importByteArray(ByteArray::self)

    override fun DescriptorScope<ByteArrayPrimitive>.describe() {
        property(ByteArrayPrimitive::self)
    }

    override fun Exporter<ByteArrayPrimitive>.describe(): ByteArrayPrimitive =
        exportByteArray(ByteArrayPrimitive::self)

    override fun Converter.convert(export: ByteArrayPrimitive): ByteArray = export.byteArrayValue
}

internal object NullableByteArrayAdapter :
    TransferAdapter<ByteArray?, OptionalPrimitive<ByteArrayPrimitive>> {

    override fun Importer<ByteArray?>.create(): OptionalPrimitive<ByteArrayPrimitive> =
        importOptionalByteArray(ByteArray?::self)

    override fun DescriptorScope<OptionalPrimitive<ByteArrayPrimitive>>.describe() {
        property(OptionalPrimitive<ByteArrayPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<ByteArrayPrimitive>>.describe():
        OptionalPrimitive<ByteArrayPrimitive> = exportOptionalByteArray(
            OptionalPrimitive<ByteArrayPrimitive>::self
        )

    override fun Converter.convert(export: OptionalPrimitive<ByteArrayPrimitive>): ByteArray? =
        export.optionalByteArrayValue
}
