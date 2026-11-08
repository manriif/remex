package shuttle.reference

import shuttle.adapter.TransferAdapter

// Adapts a builtin value to function inputs and outputs, on both the client and the server.
public interface BuiltinAdapter<Value : Any, Reference : BuiltinReference<Reference>> :
    TransferAdapter<Value, Reference>

public object BuiltinAdapters {

    public val Boolean: BuiltinAdapter<Boolean, BooleanReference>
        get() = BooleanAdapter

    public val Byte: BuiltinAdapter<Byte, ByteReference>
        get() = ByteAdapter

    public val Short: BuiltinAdapter<Short, ShortReference>
        get() = ShortAdapter

    public val Int: BuiltinAdapter<Int, IntReference>
        get() = IntAdapter

    public val Long: BuiltinAdapter<Long, LongReference>
        get() = LongAdapter

    public val Float: BuiltinAdapter<Float, FloatReference>
        get() = FloatAdapter

    public val Double: BuiltinAdapter<Double, DoubleReference>
        get() = DoubleAdapter

    public val Char: BuiltinAdapter<Char, CharReference>
        get() = CharAdapter

    public val String: BuiltinAdapter<String, StringReference>
        get() = StringAdapter

    public val ByteArray: BuiltinAdapter<ByteArray, ByteArrayReference>
        get() = ByteArrayAdapter

    public val NullableBoolean: TransferAdapter<Boolean?, OptionalReference<BooleanReference>>
        get() = NullableBooleanAdapter

    public val NullableByte: TransferAdapter<Byte?, OptionalReference<ByteReference>>
        get() = NullableByteAdapter

    public val NullableShort: TransferAdapter<Short?, OptionalReference<ShortReference>>
        get() = NullableShortAdapter

    public val NullableInt: TransferAdapter<Int?, OptionalReference<IntReference>>
        get() = NullableIntAdapter

    public val NullableLong: TransferAdapter<Long?, OptionalReference<LongReference>>
        get() = NullableLongAdapter

    public val NullableFloat: TransferAdapter<Float?, OptionalReference<FloatReference>>
        get() = NullableFloatAdapter

    public val NullableDouble: TransferAdapter<Double?, OptionalReference<DoubleReference>>
        get() = NullableDoubleAdapter

    public val NullableChar: TransferAdapter<Char?, OptionalReference<CharReference>>
        get() = NullableCharAdapter

    public val NullableString: TransferAdapter<String?, OptionalReference<StringReference>>
        get() = NullableStringAdapter

    public val NullableByteArray: TransferAdapter<ByteArray?, OptionalReference<ByteArrayReference>>
        get() = NullableByteArrayAdapter
}
