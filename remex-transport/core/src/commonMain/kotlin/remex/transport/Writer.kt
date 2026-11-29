package remex.transport

/**
 * Writes values in order, for a [Reader] to read them back.
 */
public interface Writer {

    /**
     * Writes a `Boolean`.
     */
    public fun writeBoolean(value: Boolean)

    /**
     * Writes a `Byte`.
     */
    public fun writeByte(value: Byte)

    /**
     * Writes a `Short`.
     */
    public fun writeShort(value: Short)

    /**
     * Writes an `Int`.
     */
    public fun writeInt(value: Int)

    /**
     * Writes a `Long`.
     */
    public fun writeLong(value: Long)

    /**
     * Writes a `Float`.
     */
    public fun writeFloat(value: Float)

    /**
     * Writes a `Double`.
     */
    public fun writeDouble(value: Double)

    /**
     * Writes a `Char`.
     */
    public fun writeChar(value: Char)

    /**
     * Writes a `String`.
     */
    public fun writeString(value: String)

    /**
     * Writes a `ByteArray`.
     */
    public fun writeByteArray(value: ByteArray)
}
