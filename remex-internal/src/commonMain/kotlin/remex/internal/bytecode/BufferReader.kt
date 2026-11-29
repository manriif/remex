package remex.internal.bytecode

/**
 * Reads the numbers of a bytecode as [BufferWriter] wrote them, the high byte of a number first.
 * A read past the end fails with an [IllegalArgumentException].
 */
internal class BufferReader(private val buffer: ByteArray) {

    private var position = 0

    /**
     * Whether bytes remain to be read.
     */
    val hasRemaining
        get() = position < buffer.size

    private fun ensureRemaining(count: Int) {
        require(position + count <= buffer.size) {
            "Not enough bytes: requested $count at position $position, size ${buffer.size}"
        }
    }

    /**
     * Reads a `Byte`.
     */
    fun readByte(): Byte {
        ensureRemaining(1)
        return buffer[position++]
    }

    /**
     * Reads a `Short`.
     */
    fun readShort(): Short {
        ensureRemaining(2)

        val v = ((buffer[position].toInt() and 0xFF) shl 8) or
                (buffer[position + 1].toInt() and 0xFF)

        position += 2
        return v.toShort()
    }

    /**
     * Reads an `Int`.
     */
    fun readInt(): Int {
        ensureRemaining(4)

        val v = ((buffer[position].toInt() and 0xFF) shl 24) or
                ((buffer[position + 1].toInt() and 0xFF) shl 16) or
                ((buffer[position + 2].toInt() and 0xFF) shl 8) or
                (buffer[position + 3].toInt() and 0xFF)

        position += 4
        return v
    }

    /**
     * Reads a `Long`.
     */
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
