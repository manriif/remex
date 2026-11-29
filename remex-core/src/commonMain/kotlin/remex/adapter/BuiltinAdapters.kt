package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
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

/**
 * Adapts a builtin value to the inputs and outputs of functions, on both the client and the
 * server.
 *
 * @param Value the Kotlin type of the value
 * @param Reference the type of its reference
 */
public interface BuiltinAdapter<Value : Any, Reference : BuiltinReference<Reference>> :
    InOutAdapter<Value, Reference>

/**
 * The adapters of the builtin values and of their nullable forms, for the inputs and outputs of
 * functions.
 */
@RemexGeneratedApi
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

    public val NullableBoolean: InOutAdapter<Boolean?, OptionalReference<BooleanReference>>
        get() = NullableBooleanAdapter

    public val NullableByte: InOutAdapter<Byte?, OptionalReference<ByteReference>>
        get() = NullableByteAdapter

    public val NullableShort: InOutAdapter<Short?, OptionalReference<ShortReference>>
        get() = NullableShortAdapter

    public val NullableInt: InOutAdapter<Int?, OptionalReference<IntReference>>
        get() = NullableIntAdapter

    public val NullableLong: InOutAdapter<Long?, OptionalReference<LongReference>>
        get() = NullableLongAdapter

    public val NullableFloat: InOutAdapter<Float?, OptionalReference<FloatReference>>
        get() = NullableFloatAdapter

    public val NullableDouble: InOutAdapter<Double?, OptionalReference<DoubleReference>>
        get() = NullableDoubleAdapter

    public val NullableChar: InOutAdapter<Char?, OptionalReference<CharReference>>
        get() = NullableCharAdapter

    public val NullableString: InOutAdapter<String?, OptionalReference<StringReference>>
        get() = NullableStringAdapter

    public val NullableByteArray: InOutAdapter<ByteArray?, OptionalReference<ByteArrayReference>>
        get() = NullableByteArrayAdapter
}
