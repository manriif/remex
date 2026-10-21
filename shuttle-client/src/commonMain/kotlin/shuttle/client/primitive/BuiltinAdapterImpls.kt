package shuttle.client.primitive

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.Converter
import shuttle.adapter.Exporter
import shuttle.adapter.self
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporter
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.primitive.OptionalPrimitive

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanAdapterImpl : BuiltinAdapter<Boolean, BooleanReference, BooleanPrimitive> {

    override val nullable: ValueAdapter<Boolean?, OptionalReference<BooleanReference>, OptionalPrimitive<BooleanPrimitive>>
        get() = NullableBooleanAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Boolean>, FlowReference<BooleanReference>> =
        ReferenceImportAdapter { import(Flow<Boolean>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Boolean>, FlowCollectorReference<BooleanPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Boolean>::self) }

    override fun ReferenceImporter<Boolean>.create(): BooleanReference = import(Boolean::self)

    override fun Exporter<BooleanPrimitive>.describe(): BooleanPrimitive = export(BooleanPrimitive::self)

    override fun Converter.convert(export: BooleanPrimitive): Boolean = export.value
}

internal object NullableBooleanAdapterImpl : ValueAdapter<Boolean?, OptionalReference<BooleanReference>, OptionalPrimitive<BooleanPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Boolean?>, FlowReference<OptionalReference<BooleanReference>>> =
        ReferenceImportAdapter { import(Flow<Boolean?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Boolean?>, FlowCollectorReference<OptionalPrimitive<BooleanPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Boolean?>::self) }

    override fun ReferenceImporter<Boolean?>.create(): OptionalReference<BooleanReference> = import(Boolean?::self)

    override fun Exporter<OptionalPrimitive<BooleanPrimitive>>.describe(): OptionalPrimitive<BooleanPrimitive> = export(OptionalPrimitive<BooleanPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BooleanPrimitive>): Boolean? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteAdapterImpl : BuiltinAdapter<Byte, ByteReference, BytePrimitive> {

    override val nullable: ValueAdapter<Byte?, OptionalReference<ByteReference>, OptionalPrimitive<BytePrimitive>>
        get() = NullableByteAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Byte>, FlowReference<ByteReference>> =
        ReferenceImportAdapter { import(Flow<Byte>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Byte>, FlowCollectorReference<BytePrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Byte>::self) }

    override fun ReferenceImporter<Byte>.create(): ByteReference = import(Byte::self)

    override fun Exporter<BytePrimitive>.describe(): BytePrimitive = export(BytePrimitive::self)

    override fun Converter.convert(export: BytePrimitive): Byte = export.value
}

internal object NullableByteAdapterImpl : ValueAdapter<Byte?, OptionalReference<ByteReference>, OptionalPrimitive<BytePrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Byte?>, FlowReference<OptionalReference<ByteReference>>> =
        ReferenceImportAdapter { import(Flow<Byte?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Byte?>, FlowCollectorReference<OptionalPrimitive<BytePrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Byte?>::self) }

    override fun ReferenceImporter<Byte?>.create(): OptionalReference<ByteReference> = import(Byte?::self)

    override fun Exporter<OptionalPrimitive<BytePrimitive>>.describe(): OptionalPrimitive<BytePrimitive> = export(OptionalPrimitive<BytePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BytePrimitive>): Byte? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortAdapterImpl : BuiltinAdapter<Short, ShortReference, ShortPrimitive> {

    override val nullable: ValueAdapter<Short?, OptionalReference<ShortReference>, OptionalPrimitive<ShortPrimitive>>
        get() = NullableShortAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Short>, FlowReference<ShortReference>> =
        ReferenceImportAdapter { import(Flow<Short>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Short>, FlowCollectorReference<ShortPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Short>::self) }

    override fun ReferenceImporter<Short>.create(): ShortReference = import(Short::self)

    override fun Exporter<ShortPrimitive>.describe(): ShortPrimitive = export(ShortPrimitive::self)

    override fun Converter.convert(export: ShortPrimitive): Short = export.value
}

internal object NullableShortAdapterImpl : ValueAdapter<Short?, OptionalReference<ShortReference>, OptionalPrimitive<ShortPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Short?>, FlowReference<OptionalReference<ShortReference>>> =
        ReferenceImportAdapter { import(Flow<Short?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Short?>, FlowCollectorReference<OptionalPrimitive<ShortPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Short?>::self) }

    override fun ReferenceImporter<Short?>.create(): OptionalReference<ShortReference> = import(Short?::self)

    override fun Exporter<OptionalPrimitive<ShortPrimitive>>.describe(): OptionalPrimitive<ShortPrimitive> = export(OptionalPrimitive<ShortPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ShortPrimitive>): Short? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntAdapterImpl : BuiltinAdapter<Int, IntReference, IntPrimitive> {

    override val nullable: ValueAdapter<Int?, OptionalReference<IntReference>, OptionalPrimitive<IntPrimitive>>
        get() = NullableIntAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Int>, FlowReference<IntReference>> =
        ReferenceImportAdapter { import(Flow<Int>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Int>, FlowCollectorReference<IntPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Int>::self) }

    override fun ReferenceImporter<Int>.create(): IntReference = import(Int::self)

    override fun Exporter<IntPrimitive>.describe(): IntPrimitive = export(IntPrimitive::self)

    override fun Converter.convert(export: IntPrimitive): Int = export.value
}

internal object NullableIntAdapterImpl : ValueAdapter<Int?, OptionalReference<IntReference>, OptionalPrimitive<IntPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Int?>, FlowReference<OptionalReference<IntReference>>> =
        ReferenceImportAdapter { import(Flow<Int?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Int?>, FlowCollectorReference<OptionalPrimitive<IntPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Int?>::self) }

    override fun ReferenceImporter<Int?>.create(): OptionalReference<IntReference> = import(Int?::self)

    override fun Exporter<OptionalPrimitive<IntPrimitive>>.describe(): OptionalPrimitive<IntPrimitive> = export(OptionalPrimitive<IntPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<IntPrimitive>): Int? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongAdapterImpl : BuiltinAdapter<Long, LongReference, LongPrimitive> {

    override val nullable: ValueAdapter<Long?, OptionalReference<LongReference>, OptionalPrimitive<LongPrimitive>>
        get() = NullableLongAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Long>, FlowReference<LongReference>> =
        ReferenceImportAdapter { import(Flow<Long>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Long>, FlowCollectorReference<LongPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Long>::self) }

    override fun ReferenceImporter<Long>.create(): LongReference = import(Long::self)

    override fun Exporter<LongPrimitive>.describe(): LongPrimitive = export(LongPrimitive::self)

    override fun Converter.convert(export: LongPrimitive): Long = export.value
}

internal object NullableLongAdapterImpl : ValueAdapter<Long?, OptionalReference<LongReference>, OptionalPrimitive<LongPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Long?>, FlowReference<OptionalReference<LongReference>>> =
        ReferenceImportAdapter { import(Flow<Long?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Long?>, FlowCollectorReference<OptionalPrimitive<LongPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Long?>::self) }

    override fun ReferenceImporter<Long?>.create(): OptionalReference<LongReference> = import(Long?::self)

    override fun Exporter<OptionalPrimitive<LongPrimitive>>.describe(): OptionalPrimitive<LongPrimitive> = export(OptionalPrimitive<LongPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<LongPrimitive>): Long? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatAdapterImpl : BuiltinAdapter<Float, FloatReference, FloatPrimitive> {

    override val nullable: ValueAdapter<Float?, OptionalReference<FloatReference>, OptionalPrimitive<FloatPrimitive>>
        get() = NullableFloatAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Float>, FlowReference<FloatReference>> =
        ReferenceImportAdapter { import(Flow<Float>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Float>, FlowCollectorReference<FloatPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Float>::self) }

    override fun ReferenceImporter<Float>.create(): FloatReference = import(Float::self)

    override fun Exporter<FloatPrimitive>.describe(): FloatPrimitive = export(FloatPrimitive::self)

    override fun Converter.convert(export: FloatPrimitive): Float = export.value
}

internal object NullableFloatAdapterImpl : ValueAdapter<Float?, OptionalReference<FloatReference>, OptionalPrimitive<FloatPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Float?>, FlowReference<OptionalReference<FloatReference>>> =
        ReferenceImportAdapter { import(Flow<Float?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Float?>, FlowCollectorReference<OptionalPrimitive<FloatPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Float?>::self) }

    override fun ReferenceImporter<Float?>.create(): OptionalReference<FloatReference> = import(Float?::self)

    override fun Exporter<OptionalPrimitive<FloatPrimitive>>.describe(): OptionalPrimitive<FloatPrimitive> = export(OptionalPrimitive<FloatPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<FloatPrimitive>): Float? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleAdapterImpl : BuiltinAdapter<Double, DoubleReference, DoublePrimitive> {

    override val nullable: ValueAdapter<Double?, OptionalReference<DoubleReference>, OptionalPrimitive<DoublePrimitive>>
        get() = NullableDoubleAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Double>, FlowReference<DoubleReference>> =
        ReferenceImportAdapter { import(Flow<Double>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Double>, FlowCollectorReference<DoublePrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Double>::self) }

    override fun ReferenceImporter<Double>.create(): DoubleReference = import(Double::self)

    override fun Exporter<DoublePrimitive>.describe(): DoublePrimitive = export(DoublePrimitive::self)

    override fun Converter.convert(export: DoublePrimitive): Double = export.value
}

internal object NullableDoubleAdapterImpl : ValueAdapter<Double?, OptionalReference<DoubleReference>, OptionalPrimitive<DoublePrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Double?>, FlowReference<OptionalReference<DoubleReference>>> =
        ReferenceImportAdapter { import(Flow<Double?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Double?>, FlowCollectorReference<OptionalPrimitive<DoublePrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Double?>::self) }

    override fun ReferenceImporter<Double?>.create(): OptionalReference<DoubleReference> = import(Double?::self)

    override fun Exporter<OptionalPrimitive<DoublePrimitive>>.describe(): OptionalPrimitive<DoublePrimitive> = export(OptionalPrimitive<DoublePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<DoublePrimitive>): Double? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharAdapterImpl : BuiltinAdapter<Char, CharReference, CharPrimitive> {

    override val nullable: ValueAdapter<Char?, OptionalReference<CharReference>, OptionalPrimitive<CharPrimitive>>
        get() = NullableCharAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<Char>, FlowReference<CharReference>> =
        ReferenceImportAdapter { import(Flow<Char>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Char>, FlowCollectorReference<CharPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Char>::self) }

    override fun ReferenceImporter<Char>.create(): CharReference = import(Char::self)

    override fun Exporter<CharPrimitive>.describe(): CharPrimitive = export(CharPrimitive::self)

    override fun Converter.convert(export: CharPrimitive): Char = export.value
}

internal object NullableCharAdapterImpl : ValueAdapter<Char?, OptionalReference<CharReference>, OptionalPrimitive<CharPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Char?>, FlowReference<OptionalReference<CharReference>>> =
        ReferenceImportAdapter { import(Flow<Char?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<Char?>, FlowCollectorReference<OptionalPrimitive<CharPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Char?>::self) }

    override fun ReferenceImporter<Char?>.create(): OptionalReference<CharReference> = import(Char?::self)

    override fun Exporter<OptionalPrimitive<CharPrimitive>>.describe(): OptionalPrimitive<CharPrimitive> = export(OptionalPrimitive<CharPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<CharPrimitive>): Char? = export.value
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringAdapterImpl : BuiltinAdapter<String, StringReference, StringPrimitive> {

    override val nullable: ValueAdapter<String?, OptionalReference<StringReference>, OptionalPrimitive<StringPrimitive>>
        get() = NullableStringAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<String>, FlowReference<StringReference>> =
        ReferenceImportAdapter { import(Flow<String>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<String>, FlowCollectorReference<StringPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<String>::self) }

    override fun ReferenceImporter<String>.create(): StringReference = import(String::self)

    override fun Exporter<StringPrimitive>.describe(): StringPrimitive = export(StringPrimitive::self)

    override fun Converter.convert(export: StringPrimitive): String = export.value
}

internal object NullableStringAdapterImpl : ValueAdapter<String?, OptionalReference<StringReference>, OptionalPrimitive<StringPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<String?>, FlowReference<OptionalReference<StringReference>>> =
        ReferenceImportAdapter { import(Flow<String?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<String?>, FlowCollectorReference<OptionalPrimitive<StringPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<String?>::self) }

    override fun ReferenceImporter<String?>.create(): OptionalReference<StringReference> = import(String?::self)

    override fun Exporter<OptionalPrimitive<StringPrimitive>>.describe(): OptionalPrimitive<StringPrimitive> = export(OptionalPrimitive<StringPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<StringPrimitive>): String? = export.value
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayAdapterImpl : BuiltinAdapter<ByteArray, ByteArrayReference, ByteArrayPrimitive> {

    override val nullable: ValueAdapter<ByteArray?, OptionalReference<ByteArrayReference>, OptionalPrimitive<ByteArrayPrimitive>>
        get() = NullableByteArrayAdapterImpl

    override val flow: ReferenceImportAdapter<Flow<ByteArray>, FlowReference<ByteArrayReference>> =
        ReferenceImportAdapter { import(Flow<ByteArray>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<ByteArray>, FlowCollectorReference<ByteArrayPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<ByteArray>::self) }

    override fun ReferenceImporter<ByteArray>.create(): ByteArrayReference = import(ByteArray::self)

    override fun Exporter<ByteArrayPrimitive>.describe(): ByteArrayPrimitive = export(ByteArrayPrimitive::self)

    override fun Converter.convert(export: ByteArrayPrimitive): ByteArray = export.value
}

internal object NullableByteArrayAdapterImpl : ValueAdapter<ByteArray?, OptionalReference<ByteArrayReference>, OptionalPrimitive<ByteArrayPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<ByteArray?>, FlowReference<OptionalReference<ByteArrayReference>>> =
        ReferenceImportAdapter { import(Flow<ByteArray?>::self) }

    override val collector: ReferenceImportAdapter<FlowCollector<ByteArray?>, FlowCollectorReference<OptionalPrimitive<ByteArrayPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<ByteArray?>::self) }

    override fun ReferenceImporter<ByteArray?>.create(): OptionalReference<ByteArrayReference> = import(ByteArray?::self)

    override fun Exporter<OptionalPrimitive<ByteArrayPrimitive>>.describe(): OptionalPrimitive<ByteArrayPrimitive> = export(OptionalPrimitive<ByteArrayPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ByteArrayPrimitive>): ByteArray? = export.value
}