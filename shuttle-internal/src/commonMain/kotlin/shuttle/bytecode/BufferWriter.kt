package shuttle.bytecode

public interface BufferWriter {

    public fun writeByte(value: Byte)

    public fun writeShort(value: Short)

    public fun writeInt(value: Int)

    public fun writeLong(value: Long)
}