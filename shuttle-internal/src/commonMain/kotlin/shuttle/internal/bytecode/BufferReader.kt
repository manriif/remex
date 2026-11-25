package shuttle.internal.bytecode

internal class BufferReader(private val buffer: ByteArray) {

    private var position = 0

    val hasRemaining
        get() = position < buffer.size

    private fun ensureRemaining(count: Int) {
        require(position + count <= buffer.size) {
            "Not enough bytes: requested $count at position $position, size ${buffer.size}"
        }
    }

    fun readByte(): Byte {
        ensureRemaining(1)
        return buffer[position++]
    }

    fun readShort(): Short {
        ensureRemaining(2)

        val v = ((buffer[position].toInt() and 0xFF) shl 8) or
                (buffer[position + 1].toInt() and 0xFF)

        position += 2
        return v.toShort()
    }

    fun readInt(): Int {
        ensureRemaining(4)

        val v = ((buffer[position].toInt() and 0xFF) shl 24) or
                ((buffer[position + 1].toInt() and 0xFF) shl 16) or
                ((buffer[position + 2].toInt() and 0xFF) shl 8) or
                (buffer[position + 3].toInt() and 0xFF)

        position += 4
        return v
    }

    fun readLong(): Long {
        ensureRemaining(8)
        var v = 0L

        for (i in 0 until 8) {
            v = (v shl 8) or (buffer[position + i].toLong() and 0xFF)
        }

        position += 8
        return v
    }
}
