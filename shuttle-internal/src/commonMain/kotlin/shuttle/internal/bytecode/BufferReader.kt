package shuttle.internal.bytecode

internal interface BufferReader {

    fun readByte(): Byte

    fun readShort(): Short

    fun readInt(): Int

    fun readLong(): Long
}