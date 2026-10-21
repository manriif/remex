package shuttle.primitive

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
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