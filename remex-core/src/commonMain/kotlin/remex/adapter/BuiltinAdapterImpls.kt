package remex.adapter

import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.ShortReference
import remex.reference.StringReference

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanAdapter : BuiltinAdapter<Boolean, BooleanReference> {

    override fun Importer<Boolean>.create(): BooleanReference = importBoolean(Boolean::self)

    override fun DescriptorScope<BooleanReference>.describe() {
        property(BooleanReference::self)
    }

    override fun Exporter<BooleanReference>.describe(): BooleanReference =
        exportBoolean(BooleanReference::self)

    override fun Converter.convert(export: BooleanReference): Boolean = export.booleanValue
}

internal object NullableBooleanAdapter :
    InOutAdapter<Boolean?, OptionalReference<BooleanReference>> {

    override fun Importer<Boolean?>.create(): OptionalReference<BooleanReference> =
        importOptionalBoolean(Boolean?::self)

    override fun DescriptorScope<OptionalReference<BooleanReference>>.describe() {
        property(OptionalReference<BooleanReference>::self)
    }

    override fun Exporter<OptionalReference<BooleanReference>>.describe():
        OptionalReference<BooleanReference> = exportOptionalBoolean(
            OptionalReference<BooleanReference>::self
        )

    override fun Converter.convert(export: OptionalReference<BooleanReference>): Boolean? =
        export.optionalBooleanValue
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteAdapter : BuiltinAdapter<Byte, ByteReference> {

    override fun Importer<Byte>.create(): ByteReference = importByte(Byte::self)

    override fun DescriptorScope<ByteReference>.describe() {
        property(ByteReference::self)
    }

    override fun Exporter<ByteReference>.describe(): ByteReference = exportByte(ByteReference::self)

    override fun Converter.convert(export: ByteReference): Byte = export.byteValue
}

internal object NullableByteAdapter : InOutAdapter<Byte?, OptionalReference<ByteReference>> {

    override fun Importer<Byte?>.create(): OptionalReference<ByteReference> =
        importOptionalByte(Byte?::self)

    override fun DescriptorScope<OptionalReference<ByteReference>>.describe() {
        property(OptionalReference<ByteReference>::self)
    }

    override fun Exporter<OptionalReference<ByteReference>>.describe():
        OptionalReference<ByteReference> = exportOptionalByte(
            OptionalReference<ByteReference>::self
        )

    override fun Converter.convert(export: OptionalReference<ByteReference>): Byte? =
        export.optionalByteValue
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortAdapter : BuiltinAdapter<Short, ShortReference> {

    override fun Importer<Short>.create(): ShortReference = importShort(Short::self)

    override fun DescriptorScope<ShortReference>.describe() {
        property(ShortReference::self)
    }

    override fun Exporter<ShortReference>.describe(): ShortReference =
        exportShort(ShortReference::self)

    override fun Converter.convert(export: ShortReference): Short = export.shortValue
}

internal object NullableShortAdapter : InOutAdapter<Short?, OptionalReference<ShortReference>> {

    override fun Importer<Short?>.create(): OptionalReference<ShortReference> =
        importOptionalShort(Short?::self)

    override fun DescriptorScope<OptionalReference<ShortReference>>.describe() {
        property(OptionalReference<ShortReference>::self)
    }

    override fun Exporter<OptionalReference<ShortReference>>.describe():
        OptionalReference<ShortReference> = exportOptionalShort(
            OptionalReference<ShortReference>::self
        )

    override fun Converter.convert(export: OptionalReference<ShortReference>): Short? =
        export.optionalShortValue
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntAdapter : BuiltinAdapter<Int, IntReference> {

    override fun Importer<Int>.create(): IntReference = importInt(Int::self)

    override fun DescriptorScope<IntReference>.describe() {
        property(IntReference::self)
    }

    override fun Exporter<IntReference>.describe(): IntReference = exportInt(IntReference::self)

    override fun Converter.convert(export: IntReference): Int = export.intValue
}

internal object NullableIntAdapter : InOutAdapter<Int?, OptionalReference<IntReference>> {

    override fun Importer<Int?>.create(): OptionalReference<IntReference> =
        importOptionalInt(Int?::self)

    override fun DescriptorScope<OptionalReference<IntReference>>.describe() {
        property(OptionalReference<IntReference>::self)
    }

    override fun Exporter<OptionalReference<IntReference>>.describe():
        OptionalReference<IntReference> = exportOptionalInt(OptionalReference<IntReference>::self)

    override fun Converter.convert(export: OptionalReference<IntReference>): Int? =
        export.optionalIntValue
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongAdapter : BuiltinAdapter<Long, LongReference> {

    override fun Importer<Long>.create(): LongReference = importLong(Long::self)

    override fun DescriptorScope<LongReference>.describe() {
        property(LongReference::self)
    }

    override fun Exporter<LongReference>.describe(): LongReference = exportLong(LongReference::self)

    override fun Converter.convert(export: LongReference): Long = export.longValue
}

internal object NullableLongAdapter : InOutAdapter<Long?, OptionalReference<LongReference>> {

    override fun Importer<Long?>.create(): OptionalReference<LongReference> =
        importOptionalLong(Long?::self)

    override fun DescriptorScope<OptionalReference<LongReference>>.describe() {
        property(OptionalReference<LongReference>::self)
    }

    override fun Exporter<OptionalReference<LongReference>>.describe():
        OptionalReference<LongReference> = exportOptionalLong(
            OptionalReference<LongReference>::self
        )

    override fun Converter.convert(export: OptionalReference<LongReference>): Long? =
        export.optionalLongValue
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatAdapter : BuiltinAdapter<Float, FloatReference> {

    override fun Importer<Float>.create(): FloatReference = importFloat(Float::self)

    override fun DescriptorScope<FloatReference>.describe() {
        property(FloatReference::self)
    }

    override fun Exporter<FloatReference>.describe(): FloatReference =
        exportFloat(FloatReference::self)

    override fun Converter.convert(export: FloatReference): Float = export.floatValue
}

internal object NullableFloatAdapter : InOutAdapter<Float?, OptionalReference<FloatReference>> {

    override fun Importer<Float?>.create(): OptionalReference<FloatReference> =
        importOptionalFloat(Float?::self)

    override fun DescriptorScope<OptionalReference<FloatReference>>.describe() {
        property(OptionalReference<FloatReference>::self)
    }

    override fun Exporter<OptionalReference<FloatReference>>.describe():
        OptionalReference<FloatReference> = exportOptionalFloat(
            OptionalReference<FloatReference>::self
        )

    override fun Converter.convert(export: OptionalReference<FloatReference>): Float? =
        export.optionalFloatValue
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleAdapter : BuiltinAdapter<Double, DoubleReference> {

    override fun Importer<Double>.create(): DoubleReference = importDouble(Double::self)

    override fun DescriptorScope<DoubleReference>.describe() {
        property(DoubleReference::self)
    }

    override fun Exporter<DoubleReference>.describe(): DoubleReference =
        exportDouble(DoubleReference::self)

    override fun Converter.convert(export: DoubleReference): Double = export.doubleValue
}

internal object NullableDoubleAdapter :
    InOutAdapter<Double?, OptionalReference<DoubleReference>> {

    override fun Importer<Double?>.create(): OptionalReference<DoubleReference> =
        importOptionalDouble(Double?::self)

    override fun DescriptorScope<OptionalReference<DoubleReference>>.describe() {
        property(OptionalReference<DoubleReference>::self)
    }

    override fun Exporter<OptionalReference<DoubleReference>>.describe():
        OptionalReference<DoubleReference> = exportOptionalDouble(
            OptionalReference<DoubleReference>::self
        )

    override fun Converter.convert(export: OptionalReference<DoubleReference>): Double? =
        export.optionalDoubleValue
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharAdapter : BuiltinAdapter<Char, CharReference> {

    override fun Importer<Char>.create(): CharReference = importChar(Char::self)

    override fun DescriptorScope<CharReference>.describe() {
        property(CharReference::self)
    }

    override fun Exporter<CharReference>.describe(): CharReference = exportChar(CharReference::self)

    override fun Converter.convert(export: CharReference): Char = export.charValue
}

internal object NullableCharAdapter : InOutAdapter<Char?, OptionalReference<CharReference>> {

    override fun Importer<Char?>.create(): OptionalReference<CharReference> =
        importOptionalChar(Char?::self)

    override fun DescriptorScope<OptionalReference<CharReference>>.describe() {
        property(OptionalReference<CharReference>::self)
    }

    override fun Exporter<OptionalReference<CharReference>>.describe():
        OptionalReference<CharReference> = exportOptionalChar(
            OptionalReference<CharReference>::self
        )

    override fun Converter.convert(export: OptionalReference<CharReference>): Char? =
        export.optionalCharValue
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringAdapter : BuiltinAdapter<String, StringReference> {

    override fun Importer<String>.create(): StringReference = importString(String::self)

    override fun DescriptorScope<StringReference>.describe() {
        property(StringReference::self)
    }

    override fun Exporter<StringReference>.describe(): StringReference =
        exportString(StringReference::self)

    override fun Converter.convert(export: StringReference): String = export.stringValue
}

internal object NullableStringAdapter :
    InOutAdapter<String?, OptionalReference<StringReference>> {

    override fun Importer<String?>.create(): OptionalReference<StringReference> =
        importOptionalString(String?::self)

    override fun DescriptorScope<OptionalReference<StringReference>>.describe() {
        property(OptionalReference<StringReference>::self)
    }

    override fun Exporter<OptionalReference<StringReference>>.describe():
        OptionalReference<StringReference> = exportOptionalString(
            OptionalReference<StringReference>::self
        )

    override fun Converter.convert(export: OptionalReference<StringReference>): String? =
        export.optionalStringValue
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayAdapter : BuiltinAdapter<ByteArray, ByteArrayReference> {

    override fun Importer<ByteArray>.create(): ByteArrayReference = importByteArray(ByteArray::self)

    override fun DescriptorScope<ByteArrayReference>.describe() {
        property(ByteArrayReference::self)
    }

    override fun Exporter<ByteArrayReference>.describe(): ByteArrayReference =
        exportByteArray(ByteArrayReference::self)

    override fun Converter.convert(export: ByteArrayReference): ByteArray = export.byteArrayValue
}

internal object NullableByteArrayAdapter :
    InOutAdapter<ByteArray?, OptionalReference<ByteArrayReference>> {

    override fun Importer<ByteArray?>.create(): OptionalReference<ByteArrayReference> =
        importOptionalByteArray(ByteArray?::self)

    override fun DescriptorScope<OptionalReference<ByteArrayReference>>.describe() {
        property(OptionalReference<ByteArrayReference>::self)
    }

    override fun Exporter<OptionalReference<ByteArrayReference>>.describe():
        OptionalReference<ByteArrayReference> = exportOptionalByteArray(
            OptionalReference<ByteArrayReference>::self
        )

    override fun Converter.convert(export: OptionalReference<ByteArrayReference>): ByteArray? =
        export.optionalByteArrayValue
}
