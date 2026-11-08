package shuttle.client.adapter

import shuttle.adapter.ExportAdapter
import shuttle.adapter.self
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinAdapter
import shuttle.reference.BuiltinAdapters
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal object BooleanReferenceAdapter :
    ReferenceBuiltinAdapter<Boolean, BooleanReference>,
    BuiltinAdapter<Boolean, BooleanReference> by BuiltinAdapters.Boolean {

    override val nullable: NullableBooleanReferenceAdapter
        get() = NullableBooleanReferenceAdapter

    override fun ReferenceImporter<Boolean>.create(): BooleanReference =
        importBoolean(Boolean::self)
}

internal object NullableBooleanReferenceAdapter :
    ReferenceValueAdapter<Boolean?, OptionalReference<BooleanReference>>,
    ExportAdapter<OptionalReference<BooleanReference>, Boolean?> by
    BuiltinAdapters.NullableBoolean {

    override fun ReferenceImporter<Boolean?>.create(): OptionalReference<BooleanReference> =
        importOptionalBoolean(Boolean?::self)
}

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

internal object ByteReferenceAdapter :
    ReferenceBuiltinAdapter<Byte, ByteReference>,
    BuiltinAdapter<Byte, ByteReference> by BuiltinAdapters.Byte {

    override val nullable: NullableByteReferenceAdapter
        get() = NullableByteReferenceAdapter

    override fun ReferenceImporter<Byte>.create(): ByteReference = importByte(Byte::self)
}

internal object NullableByteReferenceAdapter :
    ReferenceValueAdapter<Byte?, OptionalReference<ByteReference>>,
    ExportAdapter<OptionalReference<ByteReference>, Byte?> by BuiltinAdapters.NullableByte {

    override fun ReferenceImporter<Byte?>.create(): OptionalReference<ByteReference> =
        importOptionalByte(Byte?::self)
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

internal object ShortReferenceAdapter :
    ReferenceBuiltinAdapter<Short, ShortReference>,
    BuiltinAdapter<Short, ShortReference> by BuiltinAdapters.Short {

    override val nullable: NullableShortReferenceAdapter
        get() = NullableShortReferenceAdapter

    override fun ReferenceImporter<Short>.create(): ShortReference = importShort(Short::self)
}

internal object NullableShortReferenceAdapter :
    ReferenceValueAdapter<Short?, OptionalReference<ShortReference>>,
    ExportAdapter<OptionalReference<ShortReference>, Short?> by BuiltinAdapters.NullableShort {

    override fun ReferenceImporter<Short?>.create(): OptionalReference<ShortReference> =
        importOptionalShort(Short?::self)
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

internal object IntReferenceAdapter :
    ReferenceBuiltinAdapter<Int, IntReference>,
    BuiltinAdapter<Int, IntReference> by BuiltinAdapters.Int {

    override val nullable: NullableIntReferenceAdapter
        get() = NullableIntReferenceAdapter

    override fun ReferenceImporter<Int>.create(): IntReference = importInt(Int::self)
}

internal object NullableIntReferenceAdapter :
    ReferenceValueAdapter<Int?, OptionalReference<IntReference>>,
    ExportAdapter<OptionalReference<IntReference>, Int?> by BuiltinAdapters.NullableInt {

    override fun ReferenceImporter<Int?>.create(): OptionalReference<IntReference> =
        importOptionalInt(Int?::self)
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

internal object LongReferenceAdapter :
    ReferenceBuiltinAdapter<Long, LongReference>,
    BuiltinAdapter<Long, LongReference> by BuiltinAdapters.Long {

    override val nullable: NullableLongReferenceAdapter
        get() = NullableLongReferenceAdapter

    override fun ReferenceImporter<Long>.create(): LongReference = importLong(Long::self)
}

internal object NullableLongReferenceAdapter :
    ReferenceValueAdapter<Long?, OptionalReference<LongReference>>,
    ExportAdapter<OptionalReference<LongReference>, Long?> by BuiltinAdapters.NullableLong {

    override fun ReferenceImporter<Long?>.create(): OptionalReference<LongReference> =
        importOptionalLong(Long?::self)
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

internal object FloatReferenceAdapter :
    ReferenceBuiltinAdapter<Float, FloatReference>,
    BuiltinAdapter<Float, FloatReference> by BuiltinAdapters.Float {

    override val nullable: NullableFloatReferenceAdapter
        get() = NullableFloatReferenceAdapter

    override fun ReferenceImporter<Float>.create(): FloatReference = importFloat(Float::self)
}

internal object NullableFloatReferenceAdapter :
    ReferenceValueAdapter<Float?, OptionalReference<FloatReference>>,
    ExportAdapter<OptionalReference<FloatReference>, Float?> by BuiltinAdapters.NullableFloat {

    override fun ReferenceImporter<Float?>.create(): OptionalReference<FloatReference> =
        importOptionalFloat(Float?::self)
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

internal object DoubleReferenceAdapter :
    ReferenceBuiltinAdapter<Double, DoubleReference>,
    BuiltinAdapter<Double, DoubleReference> by BuiltinAdapters.Double {

    override val nullable: NullableDoubleReferenceAdapter
        get() = NullableDoubleReferenceAdapter

    override fun ReferenceImporter<Double>.create(): DoubleReference = importDouble(Double::self)
}

internal object NullableDoubleReferenceAdapter :
    ReferenceValueAdapter<Double?, OptionalReference<DoubleReference>>,
    ExportAdapter<OptionalReference<DoubleReference>, Double?> by BuiltinAdapters.NullableDouble {

    override fun ReferenceImporter<Double?>.create(): OptionalReference<DoubleReference> =
        importOptionalDouble(Double?::self)
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

internal object CharReferenceAdapter :
    ReferenceBuiltinAdapter<Char, CharReference>,
    BuiltinAdapter<Char, CharReference> by BuiltinAdapters.Char {

    override val nullable: NullableCharReferenceAdapter
        get() = NullableCharReferenceAdapter

    override fun ReferenceImporter<Char>.create(): CharReference = importChar(Char::self)
}

internal object NullableCharReferenceAdapter :
    ReferenceValueAdapter<Char?, OptionalReference<CharReference>>,
    ExportAdapter<OptionalReference<CharReference>, Char?> by BuiltinAdapters.NullableChar {

    override fun ReferenceImporter<Char?>.create(): OptionalReference<CharReference> =
        importOptionalChar(Char?::self)
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

internal object StringReferenceAdapter :
    ReferenceBuiltinAdapter<String, StringReference>,
    BuiltinAdapter<String, StringReference> by BuiltinAdapters.String {

    override val nullable: NullableStringReferenceAdapter
        get() = NullableStringReferenceAdapter

    override fun ReferenceImporter<String>.create(): StringReference = importString(String::self)
}

internal object NullableStringReferenceAdapter :
    ReferenceValueAdapter<String?, OptionalReference<StringReference>>,
    ExportAdapter<OptionalReference<StringReference>, String?> by BuiltinAdapters.NullableString {

    override fun ReferenceImporter<String?>.create(): OptionalReference<StringReference> =
        importOptionalString(String?::self)
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

internal object ByteArrayReferenceAdapter :
    ReferenceBuiltinAdapter<ByteArray, ByteArrayReference>,
    BuiltinAdapter<ByteArray, ByteArrayReference> by BuiltinAdapters.ByteArray {

    override val nullable: NullableByteArrayReferenceAdapter
        get() = NullableByteArrayReferenceAdapter

    override fun ReferenceImporter<ByteArray>.create(): ByteArrayReference =
        importByteArray(ByteArray::self)
}

internal object NullableByteArrayReferenceAdapter :
    ReferenceValueAdapter<ByteArray?, OptionalReference<ByteArrayReference>>,
    ExportAdapter<OptionalReference<ByteArrayReference>, ByteArray?> by
    BuiltinAdapters.NullableByteArray {

    override fun ReferenceImporter<ByteArray?>.create(): OptionalReference<ByteArrayReference> =
        importOptionalByteArray(ByteArray?::self)
}
