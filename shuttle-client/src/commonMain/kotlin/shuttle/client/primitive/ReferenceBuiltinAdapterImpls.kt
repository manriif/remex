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
import shuttle.primitive.BuiltinAdapter
import shuttle.primitive.BuiltinAdapters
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

// Builtin adapters are also ImportAdapters, so the reference overload is picked through the parameter type.
private fun <T, R> ReferenceImporter<Flow<T>>.importFlow(adapter: ReferenceImportAdapter<T, R>): FlowReference<R> =
    import(Flow<T>::self, adapter)

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanReferenceAdapter :
    ReferenceBuiltinAdapter<Boolean, BooleanReference, BooleanPrimitive>,
    BuiltinAdapter<Boolean, BooleanPrimitive> by BuiltinAdapters.Boolean {

    override val nullable: ReferenceValueAdapter<Boolean?, OptionalReference<BooleanReference>, OptionalPrimitive<BooleanPrimitive>>
        get() = NullableBooleanReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Boolean>, FlowReference<BooleanReference>> =
        ReferenceImportAdapter { importFlow(BooleanReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Boolean>, FlowCollectorReference<BooleanPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Boolean>::self, BooleanReferenceAdapter) }

    override fun ReferenceImporter<Boolean>.create(): BooleanReference = import(Boolean::self)
}

internal object NullableBooleanReferenceAdapter : ReferenceValueAdapter<Boolean?, OptionalReference<BooleanReference>, OptionalPrimitive<BooleanPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Boolean?>, FlowReference<OptionalReference<BooleanReference>>> =
        ReferenceImportAdapter { import(Flow<Boolean?>::self, NullableBooleanReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Boolean?>, FlowCollectorReference<OptionalPrimitive<BooleanPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Boolean?>::self, NullableBooleanReferenceAdapter) }

    override fun ReferenceImporter<Boolean?>.create(): OptionalReference<BooleanReference> = import(Boolean?::self)

    override fun Exporter<OptionalPrimitive<BooleanPrimitive>>.describe(): OptionalPrimitive<BooleanPrimitive> = export(OptionalPrimitive<BooleanPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BooleanPrimitive>): Boolean? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteReferenceAdapter :
    ReferenceBuiltinAdapter<Byte, ByteReference, BytePrimitive>,
    BuiltinAdapter<Byte, BytePrimitive> by BuiltinAdapters.Byte {

    override val nullable: ReferenceValueAdapter<Byte?, OptionalReference<ByteReference>, OptionalPrimitive<BytePrimitive>>
        get() = NullableByteReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Byte>, FlowReference<ByteReference>> =
        ReferenceImportAdapter { importFlow(ByteReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Byte>, FlowCollectorReference<BytePrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Byte>::self, ByteReferenceAdapter) }

    override fun ReferenceImporter<Byte>.create(): ByteReference = import(Byte::self)
}

internal object NullableByteReferenceAdapter : ReferenceValueAdapter<Byte?, OptionalReference<ByteReference>, OptionalPrimitive<BytePrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Byte?>, FlowReference<OptionalReference<ByteReference>>> =
        ReferenceImportAdapter { import(Flow<Byte?>::self, NullableByteReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Byte?>, FlowCollectorReference<OptionalPrimitive<BytePrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Byte?>::self, NullableByteReferenceAdapter) }

    override fun ReferenceImporter<Byte?>.create(): OptionalReference<ByteReference> = import(Byte?::self)

    override fun Exporter<OptionalPrimitive<BytePrimitive>>.describe(): OptionalPrimitive<BytePrimitive> = export(OptionalPrimitive<BytePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<BytePrimitive>): Byte? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortReferenceAdapter :
    ReferenceBuiltinAdapter<Short, ShortReference, ShortPrimitive>,
    BuiltinAdapter<Short, ShortPrimitive> by BuiltinAdapters.Short {

    override val nullable: ReferenceValueAdapter<Short?, OptionalReference<ShortReference>, OptionalPrimitive<ShortPrimitive>>
        get() = NullableShortReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Short>, FlowReference<ShortReference>> =
        ReferenceImportAdapter { importFlow(ShortReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Short>, FlowCollectorReference<ShortPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Short>::self, ShortReferenceAdapter) }

    override fun ReferenceImporter<Short>.create(): ShortReference = import(Short::self)
}

internal object NullableShortReferenceAdapter : ReferenceValueAdapter<Short?, OptionalReference<ShortReference>, OptionalPrimitive<ShortPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Short?>, FlowReference<OptionalReference<ShortReference>>> =
        ReferenceImportAdapter { import(Flow<Short?>::self, NullableShortReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Short?>, FlowCollectorReference<OptionalPrimitive<ShortPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Short?>::self, NullableShortReferenceAdapter) }

    override fun ReferenceImporter<Short?>.create(): OptionalReference<ShortReference> = import(Short?::self)

    override fun Exporter<OptionalPrimitive<ShortPrimitive>>.describe(): OptionalPrimitive<ShortPrimitive> = export(OptionalPrimitive<ShortPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ShortPrimitive>): Short? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntReferenceAdapter :
    ReferenceBuiltinAdapter<Int, IntReference, IntPrimitive>,
    BuiltinAdapter<Int, IntPrimitive> by BuiltinAdapters.Int {

    override val nullable: ReferenceValueAdapter<Int?, OptionalReference<IntReference>, OptionalPrimitive<IntPrimitive>>
        get() = NullableIntReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Int>, FlowReference<IntReference>> =
        ReferenceImportAdapter { importFlow(IntReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Int>, FlowCollectorReference<IntPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Int>::self, IntReferenceAdapter) }

    override fun ReferenceImporter<Int>.create(): IntReference = import(Int::self)
}

internal object NullableIntReferenceAdapter : ReferenceValueAdapter<Int?, OptionalReference<IntReference>, OptionalPrimitive<IntPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Int?>, FlowReference<OptionalReference<IntReference>>> =
        ReferenceImportAdapter { import(Flow<Int?>::self, NullableIntReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Int?>, FlowCollectorReference<OptionalPrimitive<IntPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Int?>::self, NullableIntReferenceAdapter) }

    override fun ReferenceImporter<Int?>.create(): OptionalReference<IntReference> = import(Int?::self)

    override fun Exporter<OptionalPrimitive<IntPrimitive>>.describe(): OptionalPrimitive<IntPrimitive> = export(OptionalPrimitive<IntPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<IntPrimitive>): Int? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongReferenceAdapter :
    ReferenceBuiltinAdapter<Long, LongReference, LongPrimitive>,
    BuiltinAdapter<Long, LongPrimitive> by BuiltinAdapters.Long {

    override val nullable: ReferenceValueAdapter<Long?, OptionalReference<LongReference>, OptionalPrimitive<LongPrimitive>>
        get() = NullableLongReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Long>, FlowReference<LongReference>> =
        ReferenceImportAdapter { importFlow(LongReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Long>, FlowCollectorReference<LongPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Long>::self, LongReferenceAdapter) }

    override fun ReferenceImporter<Long>.create(): LongReference = import(Long::self)
}

internal object NullableLongReferenceAdapter : ReferenceValueAdapter<Long?, OptionalReference<LongReference>, OptionalPrimitive<LongPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Long?>, FlowReference<OptionalReference<LongReference>>> =
        ReferenceImportAdapter { import(Flow<Long?>::self, NullableLongReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Long?>, FlowCollectorReference<OptionalPrimitive<LongPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Long?>::self, NullableLongReferenceAdapter) }

    override fun ReferenceImporter<Long?>.create(): OptionalReference<LongReference> = import(Long?::self)

    override fun Exporter<OptionalPrimitive<LongPrimitive>>.describe(): OptionalPrimitive<LongPrimitive> = export(OptionalPrimitive<LongPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<LongPrimitive>): Long? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatReferenceAdapter :
    ReferenceBuiltinAdapter<Float, FloatReference, FloatPrimitive>,
    BuiltinAdapter<Float, FloatPrimitive> by BuiltinAdapters.Float {

    override val nullable: ReferenceValueAdapter<Float?, OptionalReference<FloatReference>, OptionalPrimitive<FloatPrimitive>>
        get() = NullableFloatReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Float>, FlowReference<FloatReference>> =
        ReferenceImportAdapter { importFlow(FloatReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Float>, FlowCollectorReference<FloatPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Float>::self, FloatReferenceAdapter) }

    override fun ReferenceImporter<Float>.create(): FloatReference = import(Float::self)
}

internal object NullableFloatReferenceAdapter : ReferenceValueAdapter<Float?, OptionalReference<FloatReference>, OptionalPrimitive<FloatPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Float?>, FlowReference<OptionalReference<FloatReference>>> =
        ReferenceImportAdapter { import(Flow<Float?>::self, NullableFloatReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Float?>, FlowCollectorReference<OptionalPrimitive<FloatPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Float?>::self, NullableFloatReferenceAdapter) }

    override fun ReferenceImporter<Float?>.create(): OptionalReference<FloatReference> = import(Float?::self)

    override fun Exporter<OptionalPrimitive<FloatPrimitive>>.describe(): OptionalPrimitive<FloatPrimitive> = export(OptionalPrimitive<FloatPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<FloatPrimitive>): Float? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleReferenceAdapter :
    ReferenceBuiltinAdapter<Double, DoubleReference, DoublePrimitive>,
    BuiltinAdapter<Double, DoublePrimitive> by BuiltinAdapters.Double {

    override val nullable: ReferenceValueAdapter<Double?, OptionalReference<DoubleReference>, OptionalPrimitive<DoublePrimitive>>
        get() = NullableDoubleReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Double>, FlowReference<DoubleReference>> =
        ReferenceImportAdapter { importFlow(DoubleReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Double>, FlowCollectorReference<DoublePrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Double>::self, DoubleReferenceAdapter) }

    override fun ReferenceImporter<Double>.create(): DoubleReference = import(Double::self)
}

internal object NullableDoubleReferenceAdapter : ReferenceValueAdapter<Double?, OptionalReference<DoubleReference>, OptionalPrimitive<DoublePrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Double?>, FlowReference<OptionalReference<DoubleReference>>> =
        ReferenceImportAdapter { import(Flow<Double?>::self, NullableDoubleReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Double?>, FlowCollectorReference<OptionalPrimitive<DoublePrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Double?>::self, NullableDoubleReferenceAdapter) }

    override fun ReferenceImporter<Double?>.create(): OptionalReference<DoubleReference> = import(Double?::self)

    override fun Exporter<OptionalPrimitive<DoublePrimitive>>.describe(): OptionalPrimitive<DoublePrimitive> = export(OptionalPrimitive<DoublePrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<DoublePrimitive>): Double? = export.value
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharReferenceAdapter :
    ReferenceBuiltinAdapter<Char, CharReference, CharPrimitive>,
    BuiltinAdapter<Char, CharPrimitive> by BuiltinAdapters.Char {

    override val nullable: ReferenceValueAdapter<Char?, OptionalReference<CharReference>, OptionalPrimitive<CharPrimitive>>
        get() = NullableCharReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<Char>, FlowReference<CharReference>> =
        ReferenceImportAdapter { importFlow(CharReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Char>, FlowCollectorReference<CharPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<Char>::self, CharReferenceAdapter) }

    override fun ReferenceImporter<Char>.create(): CharReference = import(Char::self)
}

internal object NullableCharReferenceAdapter : ReferenceValueAdapter<Char?, OptionalReference<CharReference>, OptionalPrimitive<CharPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<Char?>, FlowReference<OptionalReference<CharReference>>> =
        ReferenceImportAdapter { import(Flow<Char?>::self, NullableCharReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<Char?>, FlowCollectorReference<OptionalPrimitive<CharPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<Char?>::self, NullableCharReferenceAdapter) }

    override fun ReferenceImporter<Char?>.create(): OptionalReference<CharReference> = import(Char?::self)

    override fun Exporter<OptionalPrimitive<CharPrimitive>>.describe(): OptionalPrimitive<CharPrimitive> = export(OptionalPrimitive<CharPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<CharPrimitive>): Char? = export.value
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringReferenceAdapter :
    ReferenceBuiltinAdapter<String, StringReference, StringPrimitive>,
    BuiltinAdapter<String, StringPrimitive> by BuiltinAdapters.String {

    override val nullable: ReferenceValueAdapter<String?, OptionalReference<StringReference>, OptionalPrimitive<StringPrimitive>>
        get() = NullableStringReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<String>, FlowReference<StringReference>> =
        ReferenceImportAdapter { importFlow(StringReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<String>, FlowCollectorReference<StringPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<String>::self, StringReferenceAdapter) }

    override fun ReferenceImporter<String>.create(): StringReference = import(String::self)
}

internal object NullableStringReferenceAdapter : ReferenceValueAdapter<String?, OptionalReference<StringReference>, OptionalPrimitive<StringPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<String?>, FlowReference<OptionalReference<StringReference>>> =
        ReferenceImportAdapter { import(Flow<String?>::self, NullableStringReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<String?>, FlowCollectorReference<OptionalPrimitive<StringPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<String?>::self, NullableStringReferenceAdapter) }

    override fun ReferenceImporter<String?>.create(): OptionalReference<StringReference> = import(String?::self)

    override fun Exporter<OptionalPrimitive<StringPrimitive>>.describe(): OptionalPrimitive<StringPrimitive> = export(OptionalPrimitive<StringPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<StringPrimitive>): String? = export.value
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayReferenceAdapter :
    ReferenceBuiltinAdapter<ByteArray, ByteArrayReference, ByteArrayPrimitive>,
    BuiltinAdapter<ByteArray, ByteArrayPrimitive> by BuiltinAdapters.ByteArray {

    override val nullable: ReferenceValueAdapter<ByteArray?, OptionalReference<ByteArrayReference>, OptionalPrimitive<ByteArrayPrimitive>>
        get() = NullableByteArrayReferenceAdapter

    override val flow: ReferenceImportAdapter<Flow<ByteArray>, FlowReference<ByteArrayReference>> =
        ReferenceImportAdapter { importFlow(ByteArrayReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<ByteArray>, FlowCollectorReference<ByteArrayPrimitive>> =
        ReferenceImportAdapter { import(FlowCollector<ByteArray>::self, ByteArrayReferenceAdapter) }

    override fun ReferenceImporter<ByteArray>.create(): ByteArrayReference = import(ByteArray::self)
}

internal object NullableByteArrayReferenceAdapter : ReferenceValueAdapter<ByteArray?, OptionalReference<ByteArrayReference>, OptionalPrimitive<ByteArrayPrimitive>> {

    override val flow: ReferenceImportAdapter<Flow<ByteArray?>, FlowReference<OptionalReference<ByteArrayReference>>> =
        ReferenceImportAdapter { import(Flow<ByteArray?>::self, NullableByteArrayReferenceAdapter) }

    override val collector: ReferenceImportAdapter<FlowCollector<ByteArray?>, FlowCollectorReference<OptionalPrimitive<ByteArrayPrimitive>>> =
        ReferenceImportAdapter { import(FlowCollector<ByteArray?>::self, NullableByteArrayReferenceAdapter) }

    override fun ReferenceImporter<ByteArray?>.create(): OptionalReference<ByteArrayReference> = import(ByteArray?::self)

    override fun Exporter<OptionalPrimitive<ByteArrayPrimitive>>.describe(): OptionalPrimitive<ByteArrayPrimitive> = export(OptionalPrimitive<ByteArrayPrimitive>::self)

    override fun Converter.convert(export: OptionalPrimitive<ByteArrayPrimitive>): ByteArray? = export.value
}