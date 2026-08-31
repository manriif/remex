package shuttle.value

import kotlin.Char
import kotlin.jvm.JvmInline

/**
 * Supported value types.
 */
public sealed interface Value<V> {

    /**
     * The backed value.
     */
    public val value: V

    /**
     * Type of the [value].
     */
    public val type: ValueType<V>

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    public value class OfBoolean(override val value: Boolean) : Value<Boolean> {

        override val type: ValueType<Boolean>
            get() = ValueType.OfBoolean

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Byte].
     */
    @JvmInline
    public value class OfByte(override val value: Byte) : Value<Byte> {

        override val type: ValueType<Byte>
            get() = ValueType.OfByte

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Short].
     */
    @JvmInline
    public value class OfShort(override val value: Short) : Value<Short> {

        override val type: ValueType<Short>
            get() = ValueType.OfShort

        override fun toString(): String = value.toString()
    }

    /**
     * Holds an [Int].
     */
    @JvmInline
    public value class OfInt(override val value: Int) : Value<Int> {

        override val type: ValueType<Int>
            get() = ValueType.OfInt

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Long].
     */
    @JvmInline
    public value class OfLong(override val value: Long) : Value<Long> {

        override val type: ValueType<Long>
            get() = ValueType.OfLong

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Float].
     */
    @JvmInline
    public value class OfFloat(override val value: Float) : Value<Float> {

        override val type: ValueType<Float>
            get() = ValueType.OfFloat

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Double].
     */
    @JvmInline
    public value class OfDouble(override val value: Double) : Value<Double> {

        override val type: ValueType<Double>
            get() = ValueType.OfDouble

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Char].
     */
    @JvmInline
    public value class OfChar(override val value: Char) : Value<Char> {

        override val type: ValueType<Char>
            get() = ValueType.OfChar

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [String].
     */
    @JvmInline
    public value class OfString(override val value: String) : Value<String> {

        override val type: ValueType<String>
            get() = ValueType.OfString

        override fun toString(): String = value
    }

    /**
     * Holds a nullable [String].
     */
    @JvmInline
    public value class OfNullableString(override val value: String?) : Value<String?> {

        override val type: ValueType<String?>
            get() = ValueType.OfNullableString

        override fun toString(): String = value ?: "null"
    }

    /**
     * Holds a [ByteArray].
     */
    @JvmInline
    public value class OfByteArray(override val value: ByteArray) : Value<ByteArray> {

        override val type: ValueType<ByteArray>
            get() = ValueType.OfByteArray

        override fun toString(): String = value.contentToString()
    }
}