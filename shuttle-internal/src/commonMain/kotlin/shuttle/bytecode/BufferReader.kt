package shuttle.bytecode

internal interface BufferReader {

    fun hasRemaining(): Boolean

    fun readByte(): Byte

    fun readShort(): Short

    fun readInt(): Int

    fun readLong(): Long
}