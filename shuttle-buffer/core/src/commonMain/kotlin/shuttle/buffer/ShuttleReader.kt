package shuttle.buffer

/**
 * Reads data from a source.
 */
public interface ShuttleReader {

    /**
     * Suspends until a [Boolean] is available and returns it.
     */
    public suspend fun readBoolean(): Boolean

    /**
     * Suspends until a [Byte] is available and returns it.
     */
    public suspend fun readByte(): Byte

    /**
     * Suspends until a [Short] is available and returns it.
     */
    public suspend fun readShort(): Short

    /**
     * Suspends until an [Int] is available and returns it.
     */
    public suspend fun readInt(): Int

    /**
     * Suspends until a [Long] is available and returns it.
     */
    public suspend fun readLong(): Long

    /**
     * Suspends until a [Float] is available and returns it.
     */
    public suspend fun readFloat(): Float

    /**
     * Suspends until a [Double] is available and returns it.
     */
    public suspend fun readDouble(): Double

    /**
     * Suspends until a [Char] is available and returns it.
     */
    public suspend fun readChar(): Char

    /**
     * Suspends until a [String] is available and returns it.
     */
    public suspend fun readString(): String

    /**
     * Suspends until a [ByteArray] is available and returns it.
     */
    public suspend fun readByteArray(): ByteArray
}