package shuttle.bytecode

import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.instruction.Instruction
import shuttle.instruction.writeInstruction

internal class BytecodeBuilder:
    Bytecode.Builder,
    UnsafeCloseableScope() {

    private val writer = Writer()

    fun writeHeader(header: Bytecode.Header) {
        writer.writeShort(header.version)
    }

    override fun addInstruction(instruction: Instruction) = notClosed {
        writer.writeInstruction(instruction)
    }

    fun build(): Bytecode = notClosed {
        Bytecode(writer.toByteArray())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Buffer
    ///////////////////////////////////////////////////////////////////////////

    private class Writer : BufferWriter {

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

        override fun writeByte(value: Byte) {
            ensureCapacity(size + 1)
            buffer[size++] = value
        }

        override fun writeShort(value: Short) {
            ensureCapacity(size + 2)
            val v = value.toInt()
            buffer[size++] = (v ushr 8).toByte()
            buffer[size++] = v.toByte()
        }

        override fun writeInt(value: Int) {
            ensureCapacity(size + 4)
            buffer[size++] = (value ushr 24).toByte()
            buffer[size++] = (value ushr 16).toByte()
            buffer[size++] = (value ushr 8).toByte()
            buffer[size++] = value.toByte()
        }

        override fun writeLong(value: Long) {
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

        fun toByteArray() = if (size == buffer.size) buffer else buffer.copyOf(size)
    }
}