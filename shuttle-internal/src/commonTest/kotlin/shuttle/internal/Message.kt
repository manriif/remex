package shuttle.internal

import shuttle.transport.Reader
import shuttle.transport.Writer

// Values read back in the order they were written, like the message of a transport.
internal class Message : Writer, Reader {

    private val values = ArrayDeque<Any>()

    override fun writeBoolean(value: Boolean) = values.addLast(value)

    override fun writeByte(value: Byte) = values.addLast(value)

    override fun writeShort(value: Short) = values.addLast(value)

    override fun writeInt(value: Int) = values.addLast(value)

    override fun writeLong(value: Long) = values.addLast(value)

    override fun writeFloat(value: Float) = values.addLast(value)

    override fun writeDouble(value: Double) = values.addLast(value)

    override fun writeChar(value: Char) = values.addLast(value)

    override fun writeString(value: String) = values.addLast(value)

    override fun writeByteArray(value: ByteArray) = values.addLast(value)

    override fun readBoolean(): Boolean = next()

    override fun readByte(): Byte = next()

    override fun readShort(): Short = next()

    override fun readInt(): Int = next()

    override fun readLong(): Long = next()

    override fun readFloat(): Float = next()

    override fun readDouble(): Double = next()

    override fun readChar(): Char = next()

    override fun readString(): String = next()

    override fun readByteArray(): ByteArray = next()

    private inline fun <reified T> next(): T {
        val value = checkNotNull(values.removeFirstOrNull()) { "Read past the end" }
        return value as T
    }
}
