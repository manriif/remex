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

    override fun Importer<Boolean>.create(): BooleanPrimitive = import(Boolean::self)

    override fun DescriptorScope<BooleanPrimitive>.describe() {
        property(BooleanPrimitive::self)
    }

    override fun Exporter<BooleanPrimitive>.describe(): BooleanPrimitive =
        export(BooleanPrimitive::self)

    override fun Converter.convert(export: BooleanPrimitive): Boolean = export.value
}

internal object NullableBooleanAdapter :
    TransferAdapter<Boolean?, OptionalPrimitive<BooleanPrimitive>> {

    override fun Importer<Boolean?>.create(): OptionalPrimitive<BooleanPrimitive> =
        import(Boolean?::self)

    override fun DescriptorScope<OptionalPrimitive<BooleanPrimitive>>.describe() {
        property(OptionalPrimitive<BooleanPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<BooleanPrimitive>>.describe():
        OptionalPrimitive<BooleanPrimitive> = export(OptionalPrimitive<BooleanPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BooleanPrimitive>): Boolean? =
        export.value
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteAdapter : BuiltinAdapter<Byte, BytePrimitive> {

    override fun Importer<Byte>.create(): BytePrimitive = import(Byte::self)

    override fun DescriptorScope<BytePrimitive>.describe() {
        property(BytePrimitive::self)
    }

    override fun Exporter<BytePrimitive>.describe(): BytePrimitive = export(BytePrimitive::self)

    override fun Converter.convert(export: BytePrimitive): Byte = export.value
}

internal object NullableByteAdapter : TransferAdapter<Byte?, OptionalPrimitive<BytePrimitive>> {

    override fun Importer<Byte?>.create(): OptionalPrimitive<BytePrimitive> = import(Byte?::self)

    override fun DescriptorScope<OptionalPrimitive<BytePrimitive>>.describe() {
        property(OptionalPrimitive<BytePrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<BytePrimitive>>.describe():
        OptionalPrimitive<BytePrimitive> = export(OptionalPrimitive<BytePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BytePrimitive>): Byte? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortAdapter : BuiltinAdapter<Short, ShortPrimitive> {

    override fun Importer<Short>.create(): ShortPrimitive = import(Short::self)

    override fun DescriptorScope<ShortPrimitive>.describe() {
        property(ShortPrimitive::self)
    }

    override fun Exporter<ShortPrimitive>.describe(): ShortPrimitive = export(ShortPrimitive::self)

    override fun Converter.convert(export: ShortPrimitive): Short = export.value
}

internal object NullableShortAdapter : TransferAdapter<Short?, OptionalPrimitive<ShortPrimitive>> {

    override fun Importer<Short?>.create(): OptionalPrimitive<ShortPrimitive> = import(Short?::self)

    override fun DescriptorScope<OptionalPrimitive<ShortPrimitive>>.describe() {
        property(OptionalPrimitive<ShortPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<ShortPrimitive>>.describe():
        OptionalPrimitive<ShortPrimitive> = export(OptionalPrimitive<ShortPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ShortPrimitive>): Short? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntAdapter : BuiltinAdapter<Int, IntPrimitive> {

    override fun Importer<Int>.create(): IntPrimitive = import(Int::self)

    override fun DescriptorScope<IntPrimitive>.describe() {
        property(IntPrimitive::self)
    }

    override fun Exporter<IntPrimitive>.describe(): IntPrimitive = export(IntPrimitive::self)

    override fun Converter.convert(export: IntPrimitive): Int = export.value
}

internal object NullableIntAdapter : TransferAdapter<Int?, OptionalPrimitive<IntPrimitive>> {

    override fun Importer<Int?>.create(): OptionalPrimitive<IntPrimitive> = import(Int?::self)

    override fun DescriptorScope<OptionalPrimitive<IntPrimitive>>.describe() {
        property(OptionalPrimitive<IntPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<IntPrimitive>>.describe():
        OptionalPrimitive<IntPrimitive> = export(OptionalPrimitive<IntPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<IntPrimitive>): Int? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongAdapter : BuiltinAdapter<Long, LongPrimitive> {

    override fun Importer<Long>.create(): LongPrimitive = import(Long::self)

    override fun DescriptorScope<LongPrimitive>.describe() {
        property(LongPrimitive::self)
    }

    override fun Exporter<LongPrimitive>.describe(): LongPrimitive = export(LongPrimitive::self)

    override fun Converter.convert(export: LongPrimitive): Long = export.value
}

internal object NullableLongAdapter : TransferAdapter<Long?, OptionalPrimitive<LongPrimitive>> {

    override fun Importer<Long?>.create(): OptionalPrimitive<LongPrimitive> = import(Long?::self)

    override fun DescriptorScope<OptionalPrimitive<LongPrimitive>>.describe() {
        property(OptionalPrimitive<LongPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<LongPrimitive>>.describe():
        OptionalPrimitive<LongPrimitive> = export(OptionalPrimitive<LongPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<LongPrimitive>): Long? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatAdapter : BuiltinAdapter<Float, FloatPrimitive> {

    override fun Importer<Float>.create(): FloatPrimitive = import(Float::self)

    override fun DescriptorScope<FloatPrimitive>.describe() {
        property(FloatPrimitive::self)
    }

    override fun Exporter<FloatPrimitive>.describe(): FloatPrimitive = export(FloatPrimitive::self)

    override fun Converter.convert(export: FloatPrimitive): Float = export.value
}

internal object NullableFloatAdapter : TransferAdapter<Float?, OptionalPrimitive<FloatPrimitive>> {

    override fun Importer<Float?>.create(): OptionalPrimitive<FloatPrimitive> = import(Float?::self)

    override fun DescriptorScope<OptionalPrimitive<FloatPrimitive>>.describe() {
        property(OptionalPrimitive<FloatPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<FloatPrimitive>>.describe():
        OptionalPrimitive<FloatPrimitive> = export(OptionalPrimitive<FloatPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<FloatPrimitive>): Float? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleAdapter : BuiltinAdapter<Double, DoublePrimitive> {

    override fun Importer<Double>.create(): DoublePrimitive = import(Double::self)

    override fun DescriptorScope<DoublePrimitive>.describe() {
        property(DoublePrimitive::self)
    }

    override fun Exporter<DoublePrimitive>.describe(): DoublePrimitive =
        export(DoublePrimitive::self)

    override fun Converter.convert(export: DoublePrimitive): Double = export.value
}

internal object NullableDoubleAdapter :
    TransferAdapter<Double?, OptionalPrimitive<DoublePrimitive>> {

    override fun Importer<Double?>.create(): OptionalPrimitive<DoublePrimitive> =
        import(Double?::self)

    override fun DescriptorScope<OptionalPrimitive<DoublePrimitive>>.describe() {
        property(OptionalPrimitive<DoublePrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<DoublePrimitive>>.describe():
        OptionalPrimitive<DoublePrimitive> = export(OptionalPrimitive<DoublePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<DoublePrimitive>): Double? =
        export.value
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharAdapter : BuiltinAdapter<Char, CharPrimitive> {

    override fun Importer<Char>.create(): CharPrimitive = import(Char::self)

    override fun DescriptorScope<CharPrimitive>.describe() {
        property(CharPrimitive::self)
    }

    override fun Exporter<CharPrimitive>.describe(): CharPrimitive = export(CharPrimitive::self)

    override fun Converter.convert(export: CharPrimitive): Char = export.value
}

internal object NullableCharAdapter : TransferAdapter<Char?, OptionalPrimitive<CharPrimitive>> {

    override fun Importer<Char?>.create(): OptionalPrimitive<CharPrimitive> = import(Char?::self)

    override fun DescriptorScope<OptionalPrimitive<CharPrimitive>>.describe() {
        property(OptionalPrimitive<CharPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<CharPrimitive>>.describe():
        OptionalPrimitive<CharPrimitive> = export(OptionalPrimitive<CharPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<CharPrimitive>): Char? = export.value
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringAdapter : BuiltinAdapter<String, StringPrimitive> {

    override fun Importer<String>.create(): StringPrimitive = import(String::self)

    override fun DescriptorScope<StringPrimitive>.describe() {
        property(StringPrimitive::self)
    }

    override fun Exporter<StringPrimitive>.describe(): StringPrimitive =
        export(StringPrimitive::self)

    override fun Converter.convert(export: StringPrimitive): String = export.value
}

internal object NullableStringAdapter :
    TransferAdapter<String?, OptionalPrimitive<StringPrimitive>> {

    override fun Importer<String?>.create(): OptionalPrimitive<StringPrimitive> =
        import(String?::self)

    override fun DescriptorScope<OptionalPrimitive<StringPrimitive>>.describe() {
        property(OptionalPrimitive<StringPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<StringPrimitive>>.describe():
        OptionalPrimitive<StringPrimitive> = export(OptionalPrimitive<StringPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<StringPrimitive>): String? =
        export.value
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayAdapter : BuiltinAdapter<ByteArray, ByteArrayPrimitive> {

    override fun Importer<ByteArray>.create(): ByteArrayPrimitive = import(ByteArray::self)

    override fun DescriptorScope<ByteArrayPrimitive>.describe() {
        property(ByteArrayPrimitive::self)
    }

    override fun Exporter<ByteArrayPrimitive>.describe(): ByteArrayPrimitive =
        export(ByteArrayPrimitive::self)

    override fun Converter.convert(export: ByteArrayPrimitive): ByteArray = export.value
}

internal object NullableByteArrayAdapter :
    TransferAdapter<ByteArray?, OptionalPrimitive<ByteArrayPrimitive>> {

    override fun Importer<ByteArray?>.create(): OptionalPrimitive<ByteArrayPrimitive> =
        import(ByteArray?::self)

    override fun DescriptorScope<OptionalPrimitive<ByteArrayPrimitive>>.describe() {
        property(OptionalPrimitive<ByteArrayPrimitive>::self)
    }

    override fun Exporter<OptionalPrimitive<ByteArrayPrimitive>>.describe():
        OptionalPrimitive<ByteArrayPrimitive> = export(OptionalPrimitive<ByteArrayPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ByteArrayPrimitive>): ByteArray? =
        export.value
}
