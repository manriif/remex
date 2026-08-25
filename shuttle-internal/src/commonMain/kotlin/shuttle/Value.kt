package shuttle

import shuttle.codec.BooleanEncoder
import shuttle.codec.ByteArrayEncoder
import shuttle.codec.ByteEncoder
import shuttle.codec.DoubleEncoder
import shuttle.codec.Encoder
import shuttle.codec.FloatEncoder
import shuttle.codec.IntEncoder
import shuttle.codec.LongEncoder
import shuttle.codec.NullableStringEncoder
import shuttle.codec.ShortEncoder
import shuttle.codec.StringEncoder
import shuttle.instruction.DataType
import kotlin.jvm.JvmInline

/**
 * Supported value types.
 */
public sealed interface Value<V> {

    /**
     * The backed value.
     */
    public val value: V

    public val dataType: DataType
    public val encoder: Encoder<V>

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    public value class OfBoolean(override val value: Boolean) : Value<Boolean> {

        override val dataType: DataType
            get() = DataType.Boolean

        override val encoder: Encoder<Boolean>
            get() = BooleanEncoder
    }

    /**
     * Holds a [Byte].
     */
    @JvmInline
    public value class OfByte(override val value: Byte) : Value<Byte> {

        override val dataType: DataType
            get() = DataType.Byte

        override val encoder: Encoder<Byte>
            get() = ByteEncoder
    }

    /**
     * Holds a [Short].
     */
    @JvmInline
    public value class OfShort(override val value: Short) : Value<Short> {

        override val dataType: DataType
            get() = DataType.Short

        override val encoder: Encoder<Short>
            get() = ShortEncoder
    }

    /**
     * Holds an [Int].
     */
    @JvmInline
    public value class OfInt(override val value: Int) : Value<Int> {

        override val dataType: DataType
            get() = DataType.Int

        override val encoder: Encoder<Int>
            get() = IntEncoder
    }

    /**
     * Holds a [Long].
     */
    @JvmInline
    public value class OfLong(override val value: Long) : Value<Long> {

        override val dataType: DataType
            get() = DataType.Long

        override val encoder: Encoder<Long>
            get() = LongEncoder
    }

    /**
     * Holds a [Float].
     */
    @JvmInline
    public value class OfFloat(override val value: Float) : Value<Float> {

        override val dataType: DataType
            get() = DataType.Float

        override val encoder: Encoder<Float>
            get() = FloatEncoder
    }

    /**
     * Holds a [Double].
     */
    @JvmInline
    public value class OfDouble(override val value: Double) : Value<Double> {

        override val dataType: DataType
            get() = DataType.Double

        override val encoder: Encoder<Double>
            get() = DoubleEncoder
    }

    /**
     * Holds a [ByteArray].
     */
    @JvmInline
    public value class OfByteArray(override val value: ByteArray) : Value<ByteArray> {

        override val dataType: DataType
            get() = DataType.ByteArray

        override val encoder: Encoder<ByteArray>
            get() = ByteArrayEncoder
    }

    /**
     * Holds a [String].
     */
    @JvmInline
    public value class OfString(override val value: String) : Value<String> {

        override val dataType: DataType
            get() = DataType.String

        override val encoder: Encoder<String>
            get() = StringEncoder
    }

    /**
     * Holds a nullable [String].
     */
    @JvmInline
    public value class OfNullableString(override val value: String?) : Value<String?> {

        override val dataType: DataType
            get() = DataType.NullableString

        override val encoder: Encoder<String?>
            get() = NullableStringEncoder
    }
}

///////////////////////////////////////////////////////////////////////////
// Encoding
///////////////////////////////////////////////////////////////////////////

context(scope: Encoder.Scope)
public fun <T> Value<T>.encode() {
    with(this.encoder) {
        scope.encode(value)
    }
}