package remex.internal.bytecode

/**
 * Writes the numbers of a bytecode into bytes that grow as needed, the high byte of a number first,
 * as [BufferReader] reads them.
 */
internal class BufferWriter {

    private var buffer = ByteArray(32)
    private var size = 0

    private fun ensureCapacity(minCapacity: Int) {
        if (minCapacity <= buffer.size) {
            return
        }

        var newCapacity = buffer.size + (buffer.size shr 1)

        if (newCapacity < minCapacity) {
            newCapacity = minCapacity
        }

        buffer = buffer.copyOf(newCapacity)
    }

    /**
     * Writes a `Byte`.
     */
    fun writeByte(value: Byte) {
        ensureCapacity(size + 1)
        buffer[size++] = value
    }

    /**
     * Writes a `Short`.
     */
    fun writeShort(value: Short) {
        ensureCapacity(size + 2)
        val v = value.toInt()
        buffer[size++] = (v ushr 8).toByte()
        buffer[size++] = v.toByte()
    }

    /**
     * Writes an `Int`.
     */
    fun writeInt(value: Int) {
        ensureCapacity(size + 4)
        buffer[size++] = (value ushr 24).toByte()
        buffer[size++] = (value ushr 16).toByte()
        buffer[size++] = (value ushr 8).toByte()
        buffer[size++] = value.toByte()
    }

    /**
     * Writes a `Long`.
     */
    fun writeLong(value: Long) {
        ensureCapacity(size + 8)
        buffer[size++] = (value ushr 56).toByte()
        buffer[size++] = (value ushr 48).toByte()
        buffer[size++] = (value ushr 40).toByte()
        buffer[size++] = (value ushr 32).toByte()
        buffer[size++] = (value ushr 24).toByte()
        buffer[size++] = (value ushr 16).toByte()
        buffer[size++] = (value ushr 8).toByte()
        buffer[size++] = value.toByte()
    }

    /**
     * Returns the bytes written so far.
     */
    fun toByteArray() = if (size == buffer.size) buffer else buffer.copyOf(size)
}
