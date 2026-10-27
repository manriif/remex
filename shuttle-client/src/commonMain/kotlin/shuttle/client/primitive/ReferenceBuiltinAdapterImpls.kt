package shuttle.client.primitive

import shuttle.adapter.ExportAdapter
import shuttle.adapter.self
import shuttle.client.adapter.ReferenceImporter
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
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
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanReferenceAdapter :
    ReferenceBuiltinAdapter<Boolean, BooleanReference, BooleanPrimitive>,
    BuiltinAdapter<Boolean, BooleanPrimitive> by BuiltinAdapters.Boolean {

    override val nullable: NullableBooleanReferenceAdapter
        get() = NullableBooleanReferenceAdapter

    override fun ReferenceImporter<Boolean>.create(): BooleanReference =
        importBoolean(Boolean::self)
}

internal object NullableBooleanReferenceAdapter :
    ReferenceValueAdapter<
            Boolean?,
            OptionalReference<BooleanReference>,
            OptionalPrimitive<BooleanPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<BooleanPrimitive>, Boolean?> by
    BuiltinAdapters.NullableBoolean {

    override fun ReferenceImporter<Boolean?>.create(): OptionalReference<BooleanReference> =
        importOptionalBoolean(Boolean?::self)
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteReferenceAdapter :
    ReferenceBuiltinAdapter<Byte, ByteReference, BytePrimitive>,
    BuiltinAdapter<Byte, BytePrimitive> by BuiltinAdapters.Byte {

    override val nullable: NullableByteReferenceAdapter
        get() = NullableByteReferenceAdapter

    override fun ReferenceImporter<Byte>.create(): ByteReference = importByte(Byte::self)
}

internal object NullableByteReferenceAdapter :
    ReferenceValueAdapter<
            Byte?,
            OptionalReference<ByteReference>,
            OptionalPrimitive<BytePrimitive>
            >,
    ExportAdapter<OptionalPrimitive<BytePrimitive>, Byte?> by BuiltinAdapters.NullableByte {

    override fun ReferenceImporter<Byte?>.create(): OptionalReference<ByteReference> =
        importOptionalByte(Byte?::self)
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortReferenceAdapter :
    ReferenceBuiltinAdapter<Short, ShortReference, ShortPrimitive>,
    BuiltinAdapter<Short, ShortPrimitive> by BuiltinAdapters.Short {

    override val nullable: NullableShortReferenceAdapter
        get() = NullableShortReferenceAdapter

    override fun ReferenceImporter<Short>.create(): ShortReference = importShort(Short::self)
}

internal object NullableShortReferenceAdapter :
    ReferenceValueAdapter<
            Short?,
            OptionalReference<ShortReference>,
            OptionalPrimitive<ShortPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<ShortPrimitive>, Short?> by BuiltinAdapters.NullableShort {

    override fun ReferenceImporter<Short?>.create(): OptionalReference<ShortReference> =
        importOptionalShort(Short?::self)
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntReferenceAdapter :
    ReferenceBuiltinAdapter<Int, IntReference, IntPrimitive>,
    BuiltinAdapter<Int, IntPrimitive> by BuiltinAdapters.Int {

    override val nullable: NullableIntReferenceAdapter
        get() = NullableIntReferenceAdapter

    override fun ReferenceImporter<Int>.create(): IntReference = importInt(Int::self)
}

internal object NullableIntReferenceAdapter :
    ReferenceValueAdapter<
            Int?,
            OptionalReference<IntReference>,
            OptionalPrimitive<IntPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<IntPrimitive>, Int?> by BuiltinAdapters.NullableInt {

    override fun ReferenceImporter<Int?>.create(): OptionalReference<IntReference> =
        importOptionalInt(Int?::self)
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongReferenceAdapter :
    ReferenceBuiltinAdapter<Long, LongReference, LongPrimitive>,
    BuiltinAdapter<Long, LongPrimitive> by BuiltinAdapters.Long {

    override val nullable: NullableLongReferenceAdapter
        get() = NullableLongReferenceAdapter

    override fun ReferenceImporter<Long>.create(): LongReference = importLong(Long::self)
}

internal object NullableLongReferenceAdapter :
    ReferenceValueAdapter<
            Long?,
            OptionalReference<LongReference>,
            OptionalPrimitive<LongPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<LongPrimitive>, Long?> by BuiltinAdapters.NullableLong {

    override fun ReferenceImporter<Long?>.create(): OptionalReference<LongReference> =
        importOptionalLong(Long?::self)
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatReferenceAdapter :
    ReferenceBuiltinAdapter<Float, FloatReference, FloatPrimitive>,
    BuiltinAdapter<Float, FloatPrimitive> by BuiltinAdapters.Float {

    override val nullable: NullableFloatReferenceAdapter
        get() = NullableFloatReferenceAdapter

    override fun ReferenceImporter<Float>.create(): FloatReference = importFloat(Float::self)
}

internal object NullableFloatReferenceAdapter :
    ReferenceValueAdapter<
            Float?,
            OptionalReference<FloatReference>,
            OptionalPrimitive<FloatPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<FloatPrimitive>, Float?> by BuiltinAdapters.NullableFloat {

    override fun ReferenceImporter<Float?>.create(): OptionalReference<FloatReference> =
        importOptionalFloat(Float?::self)
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleReferenceAdapter :
    ReferenceBuiltinAdapter<Double, DoubleReference, DoublePrimitive>,
    BuiltinAdapter<Double, DoublePrimitive> by BuiltinAdapters.Double {

    override val nullable: NullableDoubleReferenceAdapter
        get() = NullableDoubleReferenceAdapter

    override fun ReferenceImporter<Double>.create(): DoubleReference = importDouble(Double::self)
}

internal object NullableDoubleReferenceAdapter :
    ReferenceValueAdapter<
            Double?,
            OptionalReference<DoubleReference>,
            OptionalPrimitive<DoublePrimitive>
            >,
    ExportAdapter<OptionalPrimitive<DoublePrimitive>, Double?> by BuiltinAdapters.NullableDouble {

    override fun ReferenceImporter<Double?>.create(): OptionalReference<DoubleReference> =
        importOptionalDouble(Double?::self)
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharReferenceAdapter :
    ReferenceBuiltinAdapter<Char, CharReference, CharPrimitive>,
    BuiltinAdapter<Char, CharPrimitive> by BuiltinAdapters.Char {

    override val nullable: NullableCharReferenceAdapter
        get() = NullableCharReferenceAdapter

    override fun ReferenceImporter<Char>.create(): CharReference = importChar(Char::self)
}

internal object NullableCharReferenceAdapter :
    ReferenceValueAdapter<
            Char?,
            OptionalReference<CharReference>,
            OptionalPrimitive<CharPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<CharPrimitive>, Char?> by BuiltinAdapters.NullableChar {

    override fun ReferenceImporter<Char?>.create(): OptionalReference<CharReference> =
        importOptionalChar(Char?::self)
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringReferenceAdapter :
    ReferenceBuiltinAdapter<String, StringReference, StringPrimitive>,
    BuiltinAdapter<String, StringPrimitive> by BuiltinAdapters.String {

    override val nullable: NullableStringReferenceAdapter
        get() = NullableStringReferenceAdapter

    override fun ReferenceImporter<String>.create(): StringReference = importString(String::self)
}

internal object NullableStringReferenceAdapter :
    ReferenceValueAdapter<
            String?,
            OptionalReference<StringReference>,
            OptionalPrimitive<StringPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<StringPrimitive>, String?> by BuiltinAdapters.NullableString {

    override fun ReferenceImporter<String?>.create(): OptionalReference<StringReference> =
        importOptionalString(String?::self)
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayReferenceAdapter :
    ReferenceBuiltinAdapter<ByteArray, ByteArrayReference, ByteArrayPrimitive>,
    BuiltinAdapter<ByteArray, ByteArrayPrimitive> by BuiltinAdapters.ByteArray {

    override val nullable: NullableByteArrayReferenceAdapter
        get() = NullableByteArrayReferenceAdapter

    override fun ReferenceImporter<ByteArray>.create(): ByteArrayReference =
        importByteArray(ByteArray::self)
}

internal object NullableByteArrayReferenceAdapter :
    ReferenceValueAdapter<
            ByteArray?,
            OptionalReference<ByteArrayReference>,
            OptionalPrimitive<ByteArrayPrimitive>
            >,
    ExportAdapter<OptionalPrimitive<ByteArrayPrimitive>, ByteArray?> by
    BuiltinAdapters.NullableByteArray {

    override fun ReferenceImporter<ByteArray?>.create(): OptionalReference<ByteArrayReference> =
        importOptionalByteArray(ByteArray?::self)
}
