package remex.transport

/**
 * Reads values in the order that a [Writer] wrote them. Reading past the last value throws.
 */
public interface Reader {

    /**
     * Reads a `Boolean`.
     */
    public fun readBoolean(): Boolean

    /**
     * Reads a `Byte`.
     */
    public fun readByte(): Byte

    /**
     * Reads a `Short`.
     */
    public fun readShort(): Short

    /**
     * Reads an `Int`.
     */
    public fun readInt(): Int

    /**
     * Reads a `Long`.
     */
    public fun readLong(): Long

    /**
     * Reads a `Float`.
     */
    public fun readFloat(): Float

    /**
     * Reads a `Double`.
     */
    public fun readDouble(): Double

    /**
     * Reads a `Char`.
     */
    public fun readChar(): Char

    /**
     * Reads a `String`.
     */
    public fun readString(): String

    /**
     * Reads a `ByteArray`.
     */
    public fun readByteArray(): ByteArray
}
