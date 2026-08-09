package shuttle.bytecode

public class BytecodeWriter(initialCapacity: Int = 32) {

    private var buffer = ByteArray(initialCapacity)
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

    internal fun writeByte(byte: Byte) {
        ensureCapacity(size + 1)
        buffer[size++] = byte
    }

    internal fun writeShort(value: Short) {
        ensureCapacity(size + 2)

        val v = value.toInt()
        buffer[size++] = (v ushr 8).toByte()
        buffer[size++] = v.toByte()
    }

    internal fun writeInt(value: Int) {
        ensureCapacity(size + 4)

        buffer[size++] = (value ushr 24).toByte()
        buffer[size++] = (value ushr 16).toByte()
        buffer[size++] = (value ushr 8).toByte()
        buffer[size++] = value.toByte()
    }

    internal fun writeLong(value: Long) {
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

    internal fun appendBytes(
        bytes: ByteArray,
        offset: Int = 0,
        length: Int = bytes.size
    ) {
        ensureCapacity(size + length)
        bytes.copyInto(buffer, size, offset, offset + length)
        size += length
    }

    public fun toByteCode(): Bytecode =
        Bytecode(if (size == buffer.size) buffer else buffer.copyOf(size))
}