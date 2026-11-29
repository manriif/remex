package remex.transport.ktor.internal

import remex.transport.Sink
import remex.utils.closeable.UnsafeCloseableScope

/**
 * Writes the values of a message as the bytes of one frame, without their types. It is closed
 * once the message is sent.
 *
 * Ints and longs take zigzag LEB128, since most are small. Other numbers are big-endian in fixed
 * width, a char is its code, a string is in UTF-8, and a byte array follows its size.
 */
internal class FrameSink(capacity: Int = INITIAL_CAPACITY) :
    Sink,
    UnsafeCloseableScope() {

    private var bytes = ByteArray(capacity)
    private var size = 0

    // The bytes written, without a copy when they fill the capacity.
    fun toByteArray(): ByteArray = if (size == bytes.size) bytes else bytes.copyOf(size)

    override fun writeBoolean(value: Boolean) = writeByte(if (value) TRUE else FALSE)

    override fun writeByte(value: Byte) {
        room(1)
        bytes[size++] = value
    }

    override fun writeShort(value: Short) = writeBits(value.toLong(), 2)

    override fun writeInt(value: Int) = writeVarInt((value shl 1) xor (value shr 31))

    override fun writeLong(value: Long) = writeVarLong((value shl 1) xor (value shr 63))

    override fun writeFloat(value: Float) = writeBits(value.toRawBits().toLong(), 4)

    override fun writeDouble(value: Double) = writeBits(value.toRawBits(), 8)

    override fun writeChar(value: Char) = writeBits(value.code.toLong(), 2)

    // A lone surrogate, which UTF-8 cannot carry, becomes a question mark on every platform.
    override fun writeString(value: String) {
        val length = value.utf8Size()

        writeVarInt(length)
        room(length)

        var index = 0

        while (index < value.length) {
            val char = value[index++]
            val code = char.code

            when {
                code < 0x80 -> put(code)

                code < 0x800 -> {
                    put(0xC0 or (code shr 6))
                    put(0x80 or (code and 0x3F))
                }

                char.isHighSurrogate() && index < value.length && value[index].isLowSurrogate() -> {
                    val point = 0x10000 + (code - 0xD800 shl 10) + (value[index++].code - 0xDC00)

                    put(0xF0 or (point shr 18))
                    put(0x80 or (point shr 12 and 0x3F))
                    put(0x80 or (point shr 6 and 0x3F))
                    put(0x80 or (point and 0x3F))
                }

                char.isSurrogate() -> put('?'.code)

                else -> {
                    put(0xE0 or (code shr 12))
                    put(0x80 or (code shr 6 and 0x3F))
                    put(0x80 or (code and 0x3F))
                }
            }
        }
    }

    override fun writeByteArray(value: ByteArray) {
        writeVarInt(value.size)
        write(value)
    }

    fun write(value: ByteArray) {
        room(value.size)
        value.copyInto(bytes, size)
        size += value.size
    }

    // An unsigned LEB128: seven bits per byte, low bits first, the high bit set on all but the
    // last.
    fun writeVarInt(value: Int) = writeVarLong(value.toLong() and 0xFFFFFFFFL)

    fun writeVarLong(value: Long) {
        var remaining = value

        while (remaining and 0x7FL.inv() != 0L) {
            writeByte((remaining and 0x7F or 0x80).toByte())
            remaining = remaining ushr 7
        }

        writeByte(remaining.toByte())
    }

    private fun writeBits(value: Long, count: Int) {
        room(count)

        for (shift in count - 1 downTo 0) {
            bytes[size++] = (value ushr shift * 8).toByte()
        }
    }

    // After room reserved the bytes.
    private fun put(byte: Int) {
        bytes[size++] = byte.toByte()
    }

    private fun room(count: Int) {
        ensureNotClosed { "The message was already sent" }

        if (size + count > bytes.size) {
            bytes = bytes.copyOf(maxOf(bytes.size * 2, size + count))
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Sizes
///////////////////////////////////////////////////////////////////////////

// The UTF-8 bytes of a string, as the sink writes them.
private fun String.utf8Size(): Int {
    var size = 0
    var index = 0

    while (index < length) {
        val char = this[index++]

        size += when {
            char.code < 0x80 -> 1
            char.code < 0x800 -> 2

            char.isHighSurrogate() && index < length && this[index].isLowSurrogate() -> {
                index++
                4
            }

            char.isSurrogate() -> 1
            else -> 3
        }
    }

    return size
}

/**
 * Returns how many bytes a number takes in unsigned LEB128.
 */
internal fun varLongSize(value: Long): Int =
    maxOf(1, (Long.SIZE_BITS + 6 - value.countLeadingZeroBits()) / 7)

private const val INITIAL_CAPACITY = 128

internal const val TRUE: Byte = 1
internal const val FALSE: Byte = 0
