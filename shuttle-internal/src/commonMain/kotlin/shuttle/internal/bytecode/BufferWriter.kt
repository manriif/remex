package shuttle.internal.bytecode

internal interface BufferWriter {

    fun writeByte(value: Byte)

    fun writeShort(value: Short)

    fun writeInt(value: Int)

    fun writeLong(value: Long)
}