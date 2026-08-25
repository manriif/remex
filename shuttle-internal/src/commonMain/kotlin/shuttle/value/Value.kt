package shuttle.value

import kotlin.jvm.JvmInline

/**
 * Supported value types.
 */
public sealed interface Value<V> {

    /**
     * The backed value.
     */
    public val value: V

    public val dataType: DataType<V>

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    public value class OfBoolean(override val value: Boolean) : Value<Boolean> {

        override val dataType: DataType.OfBoolean
            get() = DataType.OfBoolean
    }

    /**
     * Holds a [Byte].
     */
    @JvmInline
    public value class OfByte(override val value: Byte) : Value<Byte> {

        override val dataType: DataType.OfByte
            get() = DataType.OfByte
    }

    /**
     * Holds a [Short].
     */
    @JvmInline
    public value class OfShort(override val value: Short) : Value<Short> {

        override val dataType: DataType.OfShort
            get() = DataType.OfShort
    }

    /**
     * Holds an [Int].
     */
    @JvmInline
    public value class OfInt(override val value: Int) : Value<Int> {

        override val dataType: DataType.OfInt
            get() = DataType.OfInt
    }

    /**
     * Holds a [Long].
     */
    @JvmInline
    public value class OfLong(override val value: Long) : Value<Long> {

        override val dataType: DataType.OfLong
            get() = DataType.OfLong
    }

    /**
     * Holds a [Float].
     */
    @JvmInline
    public value class OfFloat(override val value: Float) : Value<Float> {

        override val dataType: DataType.OfFloat
            get() = DataType.OfFloat
    }

    /**
     * Holds a [Double].
     */
    @JvmInline
    public value class OfDouble(override val value: Double) : Value<Double> {

        override val dataType: DataType.OfDouble
            get() = DataType.OfDouble
    }

    /**
     * Holds a [ByteArray].
     */
    @JvmInline
    public value class OfByteArray(override val value: ByteArray) : Value<ByteArray> {

        override val dataType: DataType.OfByteArray
            get() = DataType.OfByteArray
    }

    /**
     * Holds a [String].
     */
    @JvmInline
    public value class OfString(override val value: String) : Value<String> {

        override val dataType: DataType.OfString
            get() = DataType.OfString
    }

    /**
     * Holds a nullable [String].
     */
    @JvmInline
    public value class OfNullableString(override val value: String?) : Value<String?> {

        override val dataType: DataType.OfNullableString
            get() = DataType.OfNullableString
    }
}