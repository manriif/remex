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

    /**
     * Type of the [value].
     */
    public val type: ValueType<V>

    ///////////////////////////////////////////////////////////////////////////
    // Primitives
    ///////////////////////////////////////////////////////////////////////////

    public sealed interface Primitive<V : Any> : Value<V> {

        override val type: ValueType.Primitive<V>
    }

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    public value class OfBoolean(override val value: Boolean) : Primitive<Boolean> {

        override val type: ValueType.OfBoolean
            get() = ValueType.OfBoolean

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Byte].
     */
    @JvmInline
    public value class OfByte(override val value: Byte) : Primitive<Byte> {

        override val type: ValueType.OfByte
            get() = ValueType.OfByte

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Short].
     */
    @JvmInline
    public value class OfShort(override val value: Short) : Primitive<Short> {

        override val type: ValueType.OfShort
            get() = ValueType.OfShort

        override fun toString(): String = value.toString()
    }

    /**
     * Holds an [Int].
     */
    @JvmInline
    public value class OfInt(override val value: Int) : Primitive<Int> {

        override val type: ValueType.OfInt
            get() = ValueType.OfInt

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Long].
     */
    @JvmInline
    public value class OfLong(override val value: Long) : Primitive<Long> {

        override val type: ValueType.OfLong
            get() = ValueType.OfLong

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Float].
     */
    @JvmInline
    public value class OfFloat(override val value: Float) : Primitive<Float> {

        override val type: ValueType.OfFloat
            get() = ValueType.OfFloat

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Double].
     */
    @JvmInline
    public value class OfDouble(override val value: Double) : Primitive<Double> {

        override val type: ValueType.OfDouble
            get() = ValueType.OfDouble

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Char].
     */
    @JvmInline
    public value class OfChar(override val value: Char) : Primitive<Char> {

        override val type: ValueType.OfChar
            get() = ValueType.OfChar

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [String].
     */
    @JvmInline
    public value class OfString(override val value: String) : Primitive<String> {

        override val type: ValueType.OfString
            get() = ValueType.OfString

        override fun toString(): String = value
    }

    /**
     * Holds a [ByteArray].
     */
    @JvmInline
    public value class OfByteArray(override val value: ByteArray) : Primitive<ByteArray> {

        override val type: ValueType.OfByteArray
            get() = ValueType.OfByteArray

        override fun toString(): String = value.contentToString()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public data class OfNullable<V : Any>(
        public val inner: Value<V>?,
        override val type: ValueType<V?>
    ) : Value<V?> {

        override val value: V?
            get() = inner?.value

        override fun toString(): String = inner?.toString() ?: "null"
    }
}