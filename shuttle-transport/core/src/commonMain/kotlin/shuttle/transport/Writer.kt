package shuttle.transport

// Writes values in order.
public interface Writer {

    public fun writeBoolean(value: Boolean)

    public fun writeByte(value: Byte)

    public fun writeShort(value: Short)

    public fun writeInt(value: Int)

    public fun writeLong(value: Long)

    public fun writeFloat(value: Float)

    public fun writeDouble(value: Double)

    public fun writeChar(value: Char)

    public fun writeString(value: String)

    public fun writeByteArray(value: ByteArray)
}
