package remex.transport.memory

import remex.transport.Sink
import remex.utils.closeable.UnsafeCloseableScope

/**
 * Collects the values of a message. It is closed once the message is sent.
 */
internal class MemorySink :
    Sink,
    UnsafeCloseableScope() {

    val values = mutableListOf<Any>()

    private fun write(value: Any) {
        ensureNotClosed { "The message was already sent" }
        values.add(value)
    }

    override fun writeBoolean(value: Boolean) = write(value)

    override fun writeByte(value: Byte) = write(value)

    override fun writeShort(value: Short) = write(value)

    override fun writeInt(value: Int) = write(value)

    override fun writeLong(value: Long) = write(value)

    override fun writeFloat(value: Float) = write(value)

    override fun writeDouble(value: Double) = write(value)

    override fun writeChar(value: Char) = write(value)

    override fun writeString(value: String) = write(value)

    override fun writeByteArray(value: ByteArray) = write(value)
}