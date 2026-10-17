package shuttle.buffer.memory

import kotlin.jvm.JvmInline

/**
 * Supported element types.
 */
internal sealed interface MemoryElement<Value : Any> {

    /**
     * In memory value.
     */
    val value: Value

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    value class OfBoolean(override val value: Boolean) : MemoryElement<Boolean>

    /**
     * Holds a [Byte].
     */
    @JvmInline
    value class OfByte(override val value: Byte) : MemoryElement<Byte>

    /**
     * Holds a [Short].
     */
    @JvmInline
    value class OfShort(override val value: Short) : MemoryElement<Short>

    /**
     * Holds an [Int].
     */
    @JvmInline
    value class OfInt(override val value: Int) : MemoryElement<Int>

    /**
     * Holds a [Long].
     */
    @JvmInline
    value class OfLong(override val value: Long) : MemoryElement<Long>

    /**
     * Holds a [Float].
     */
    @JvmInline
    value class OfFloat(override val value: Float) : MemoryElement<Float>

    /**
     * Holds a [Double].
     */
    @JvmInline
    value class OfDouble(override val value: Double) : MemoryElement<Double>

    /**
     * Holds a [Char].
     */
    @JvmInline
    value class OfChar(override val value: Char) : MemoryElement<Char>

    /**
     * Holds a [String].
     */
    @JvmInline
    value class OfString(override val value: String) : MemoryElement<String>

    /**
     * Holds a [ByteArray].
     */
    @JvmInline
    value class OfByteArray(override val value: ByteArray) : MemoryElement<ByteArray>
}