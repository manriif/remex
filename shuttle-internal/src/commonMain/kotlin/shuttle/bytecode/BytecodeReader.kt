package shuttle.bytecode

public class BytecodeReader internal constructor(private val buffer: ByteArray) {

    private var position = 0

    internal val remaining: Int
        get() = buffer.size - position

    internal fun hasRemaining(): Boolean = position < buffer.size

    private fun ensureRemaining(count: Int) {
        require(position + count <= buffer.size) {
            "Not enough bytes: requested $count at position $position, size ${buffer.size}"
        }
    }

    internal fun readByte(): Byte {
        ensureRemaining(1)
        return buffer[position++]
    }

    internal fun readShort(): Short {
        ensureRemaining(2)

        val v = ((buffer[position].toInt() and 0xFF) shl 8) or
                (buffer[position + 1].toInt() and 0xFF)

        position += 2
        return v.toShort()
    }

    internal fun readInt(): Int {
        ensureRemaining(4)

        val v = ((buffer[position].toInt() and 0xFF) shl 24) or
                ((buffer[position + 1].toInt() and 0xFF) shl 16) or
                ((buffer[position + 2].toInt() and 0xFF) shl 8) or
                (buffer[position + 3].toInt() and 0xFF)

        position += 4
        return v
    }

    internal fun readLong(): Long {
        ensureRemaining(8)
        var v = 0L

        for (i in 0 until 8) {
            v = (v shl 8) or (buffer[position + i].toLong() and 0xFF)
        }

        position += 8
        return v
    }

    internal fun readBytes(length: Int): ByteArray {
        ensureRemaining(length)
        val result = buffer.copyOfRange(position, position + length)
        position += length
        return result
    }
}