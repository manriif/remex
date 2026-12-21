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
public sealed interface BuiltinAdapter<Value : Any, Reference : BuiltinReference<Reference>> :
    LeafAdapter<Value, Reference> {

    /**
     * Which builtin this adapts.
     */
    public val kind: BuiltinKind

    /**
     * The adapter of the nullable form of the builtin, one leaf that takes the null.
     */
    public val nullable: NullableBuiltinAdapter<Value, Reference>

    // Its one leaf takes the null itself, so its absent form and its nullable form are that leaf
    // alone.
    override fun Leaves.absent() {
        absent(1)
    }

    override fun Leaves.absentNullable() {
        absent(1)
    }
}

/**
 * Adapts the nullable form of a builtin, one leaf that takes the null.
 */
public sealed interface NullableBuiltinAdapter<
    Value : Any,
    Reference : BuiltinReference<Reference>
> : LeafAdapter<Value?, OptionalReference<Reference>> {

    /**
     * The adapter of the builtin itself.
     */
    public val builtin: BuiltinAdapter<Value, Reference>

    // Its one leaf is absent like the leaf of the builtin.
    override fun Leaves.absent() {
        absent(1)
    }

    override fun Leaves.absentNullable() {
        absent(1)
    }
}

/**
 * The builtin values, which cross as one leaf each.
 */
public enum class BuiltinKind {
    Boolean,
    Byte,
    Short,
    Int,
    Long,
    Float,
    Double,
    Char,
    String,
    ByteArray
}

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

    public val NullableBoolean: NullableBuiltinAdapter<Boolean, BooleanReference>
        get() = NullableBooleanAdapter

    public val NullableByte: NullableBuiltinAdapter<Byte, ByteReference>
        get() = NullableByteAdapter

    public val NullableShort: NullableBuiltinAdapter<Short, ShortReference>
        get() = NullableShortAdapter

    public val NullableInt: NullableBuiltinAdapter<Int, IntReference>
        get() = NullableIntAdapter

    public val NullableLong: NullableBuiltinAdapter<Long, LongReference>
        get() = NullableLongAdapter

    public val NullableFloat: NullableBuiltinAdapter<Float, FloatReference>
        get() = NullableFloatAdapter

    public val NullableDouble: NullableBuiltinAdapter<Double, DoubleReference>
        get() = NullableDoubleAdapter

    public val NullableChar: NullableBuiltinAdapter<Char, CharReference>
        get() = NullableCharAdapter

    public val NullableString: NullableBuiltinAdapter<String, StringReference>
        get() = NullableStringAdapter

    public val NullableByteArray: NullableBuiltinAdapter<ByteArray, ByteArrayReference>
        get() = NullableByteArrayAdapter
}
