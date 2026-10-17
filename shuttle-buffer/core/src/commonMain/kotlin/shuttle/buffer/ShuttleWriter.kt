package shuttle.buffer

/**
 * Writes data to a suspend sink.
 */
public interface ShuttleWriter {

    /**
     * Writes the given [Boolean] to the sink.
     */
    public suspend fun writeBoolean(value: Boolean)

    /**
     * Writes the given [Byte] to the sink.
     */
    public suspend fun writeByte(value: Byte)

    /**
     * Writes the given [Short] to the sink.
     */
    public suspend fun writeShort(value: Short)

    /**
     * Writes the given [Int] to the sink.
     */
    public suspend fun writeInt(value: Int)

    /**
     * Writes the given [Long] to the sink.
     */
    public suspend fun writeLong(value: Long)

    /**
     * Writes the given [Float] to the sink.
     */
    public suspend fun writeFloat(value: Float)

    /**
     * Writes the given [Double] to the sink.
     */
    public suspend fun writeDouble(value: Double)

    /**
     * Writes the given [Char] to the sink.
     */
    public suspend fun writeChar(value: Char)

    /**
     * Writes the given [String] to the sink.
     */
    public suspend fun writeString(value: String)

    /**
     * Writes the given [ByteArray] to the sink.
     */
    public suspend fun writeByteArray(value: ByteArray)
}