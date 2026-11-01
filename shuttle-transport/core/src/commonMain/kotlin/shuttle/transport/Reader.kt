package shuttle.transport

// Reads values in the order they were written. Reading past the last value throws.
public interface Reader {

    public fun readBoolean(): Boolean

    public fun readByte(): Byte

    public fun readShort(): Short

    public fun readInt(): Int

    public fun readLong(): Long

    public fun readFloat(): Float

    public fun readDouble(): Double

    public fun readChar(): Char

    public fun readString(): String

    public fun readByteArray(): ByteArray
}
