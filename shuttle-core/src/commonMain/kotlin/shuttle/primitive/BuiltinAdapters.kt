package shuttle.primitive

import shuttle.adapter.TransferAdapter

// Adapts a builtin value to function inputs and outputs, on both the client and the server.
public interface BuiltinAdapter<Value : Any, Primitive : BuiltinPrimitive> :
    TransferAdapter<Value, Primitive>

public object BuiltinAdapters {

    public val Boolean: BuiltinAdapter<Boolean, BooleanPrimitive>
        get() = BooleanAdapter

    public val Byte: BuiltinAdapter<Byte, BytePrimitive>
        get() = ByteAdapter

    public val Short: BuiltinAdapter<Short, ShortPrimitive>
        get() = ShortAdapter

    public val Int: BuiltinAdapter<Int, IntPrimitive>
        get() = IntAdapter

    public val Long: BuiltinAdapter<Long, LongPrimitive>
        get() = LongAdapter

    public val Float: BuiltinAdapter<Float, FloatPrimitive>
        get() = FloatAdapter

    public val Double: BuiltinAdapter<Double, DoublePrimitive>
        get() = DoubleAdapter

    public val Char: BuiltinAdapter<Char, CharPrimitive>
        get() = CharAdapter

    public val String: BuiltinAdapter<String, StringPrimitive>
        get() = StringAdapter

    public val ByteArray: BuiltinAdapter<ByteArray, ByteArrayPrimitive>
        get() = ByteArrayAdapter

    public val NullableBoolean: TransferAdapter<Boolean?, OptionalPrimitive<BooleanPrimitive>>
        get() = NullableBooleanAdapter

    public val NullableByte: TransferAdapter<Byte?, OptionalPrimitive<BytePrimitive>>
        get() = NullableByteAdapter

    public val NullableShort: TransferAdapter<Short?, OptionalPrimitive<ShortPrimitive>>
        get() = NullableShortAdapter

    public val NullableInt: TransferAdapter<Int?, OptionalPrimitive<IntPrimitive>>
        get() = NullableIntAdapter

    public val NullableLong: TransferAdapter<Long?, OptionalPrimitive<LongPrimitive>>
        get() = NullableLongAdapter

    public val NullableFloat: TransferAdapter<Float?, OptionalPrimitive<FloatPrimitive>>
        get() = NullableFloatAdapter

    public val NullableDouble: TransferAdapter<Double?, OptionalPrimitive<DoublePrimitive>>
        get() = NullableDoubleAdapter

    public val NullableChar: TransferAdapter<Char?, OptionalPrimitive<CharPrimitive>>
        get() = NullableCharAdapter

    public val NullableString: TransferAdapter<String?, OptionalPrimitive<StringPrimitive>>
        get() = NullableStringAdapter

    public val NullableByteArray: TransferAdapter<ByteArray?, OptionalPrimitive<ByteArrayPrimitive>>
        get() = NullableByteArrayAdapter
}
