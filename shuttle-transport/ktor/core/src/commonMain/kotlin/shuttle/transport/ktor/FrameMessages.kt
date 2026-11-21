package shuttle.transport.ktor

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.readDouble
import kotlinx.io.readFloat
import kotlinx.io.readString
import kotlinx.io.writeDouble
import kotlinx.io.writeFloat
import kotlinx.io.writeString
import shuttle.transport.Sink
import shuttle.transport.Source
import shuttle.utils.closeable.UnsafeCloseableScope

// The values of a message as the bytes of one frame, without their types: numbers in fixed width,
// a char as its code, strings in UTF-8 and byte arrays after their size. Closed once the message is
// sent.
internal class FrameSink :
    Sink,
    UnsafeCloseableScope() {

    val bytes = Buffer()

    private fun writing(): Buffer {
        ensureNotClosed { "The message was already sent" }
        return bytes
    }

    override fun writeBoolean(value: Boolean) = writing().writeByte(if (value) TRUE else FALSE)

    override fun writeByte(value: Byte) = writing().writeByte(value)

    override fun writeShort(value: Short) = writing().writeShort(value)

    override fun writeInt(value: Int) = writing().writeInt(value)

    override fun writeLong(value: Long) = writing().writeLong(value)

    override fun writeFloat(value: Float) = writing().writeFloat(value)

    override fun writeDouble(value: Double) = writing().writeDouble(value)

    override fun writeChar(value: Char) = writing().writeShort(value.code.toShort())

    override fun writeString(value: String) {
        val utf8 = Buffer()
        utf8.writeString(value)

        val bytes = writing()

        bytes.writeInt(utf8.size.toInt())
        bytes.write(utf8, utf8.size)
    }

    override fun writeByteArray(value: ByteArray) {
        val bytes = writing()

        bytes.writeInt(value.size)
        bytes.write(value)
    }
}

// The values of a received frame. A size is checked against the bytes left before anything is
// read, so a hostile peer cannot make the reader allocate more than its frame holds.
internal class FrameSource(private val bytes: Buffer) : Source {

    override fun exhausted(): Boolean = bytes.exhausted()

    override fun readBoolean(): Boolean = when (val value = bytes.readByte()) {
        TRUE -> true
        FALSE -> false
        else -> error("Expected a boolean but read $value")
    }

    override fun readByte(): Byte = bytes.readByte()

    override fun readShort(): Short = bytes.readShort()

    override fun readInt(): Int = bytes.readInt()

    override fun readLong(): Long = bytes.readLong()

    override fun readFloat(): Float = bytes.readFloat()

    override fun readDouble(): Double = bytes.readDouble()

    override fun readChar(): Char = Char(bytes.readShort().toUShort())

    override fun readString(): String = bytes.readString(readSize().toLong())

    override fun readByteArray(): ByteArray = bytes.readByteArray(readSize())

    private fun readSize(): Int {
        val size = bytes.readInt()

        check(size >= 0 && size <= bytes.size) {
            "A value of $size bytes overruns its message"
        }

        return size
    }
}

private const val TRUE: Byte = 1
private const val FALSE: Byte = 0
