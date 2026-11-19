package shuttle.internal.bytecode

import shuttle.internal.codec.Decoder
import shuttle.internal.codec.Encoder
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.readInstruction
import shuttle.transport.Reader
import shuttle.transport.Writer
import kotlin.jvm.JvmInline

@Suppress("ArrayInDataClass")
@JvmInline
public value class Bytecode(private val code: ByteArray) {

    public val size: Int
        get() = code.size

    public fun instructions(): Sequence<Instruction> = sequence {
        val reader = CodeReader(code)

        while (reader.hasRemaining) {
            yield(
                try {
                    reader.readInstruction()
                } catch (cause: Throwable) {
                    throw InvalidBytecodeException("Incomplete instruction", cause)
                }
            )
        }
    }

    override fun toString(): String = code.contentToString()

    ///////////////////////////////////////////////////////////////////////////
    // Code reader
    ///////////////////////////////////////////////////////////////////////////

    private class CodeReader(private val buffer: ByteArray) : BufferReader {

        private var position = 0

        val hasRemaining
            get() = position < buffer.size

        private fun ensureRemaining(count: Int) {
            require(position + count <= buffer.size) {
                "Not enough bytes: requested $count at position $position, size ${buffer.size}"
            }
        }

        override fun readByte(): Byte {
            ensureRemaining(1)
            return buffer[position++]
        }

        override fun readShort(): Short {
            ensureRemaining(2)

            val v = ((buffer[position].toInt() and 0xFF) shl 8) or
                    (buffer[position + 1].toInt() and 0xFF)

            position += 2
            return v.toShort()
        }

        override fun readInt(): Int {
            ensureRemaining(4)

            val v = ((buffer[position].toInt() and 0xFF) shl 24) or
                    ((buffer[position + 1].toInt() and 0xFF) shl 16) or
                    ((buffer[position + 2].toInt() and 0xFF) shl 8) or
                    (buffer[position + 3].toInt() and 0xFF)

            position += 4
            return v
        }

        override fun readLong(): Long {
            ensureRemaining(8)
            var v = 0L

            for (i in 0 until 8) {
                v = (v shl 8) or (buffer[position + i].toLong() and 0xFF)
            }

            position += 8
            return v
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Builder {

        public fun addInstruction(instruction: Instruction)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object Codec : Encoder<Bytecode>, Decoder<Bytecode> {

        // Programs carry no version, the handshake checks the protocol once per session.
        public fun build(block: Builder.() -> Unit): Bytecode = BytecodeBuilder().use { builder ->
            builder.apply(block).build()
        }

        override fun Writer.encode(value: Bytecode): Unit = writeByteArray(value.code)

        override fun Reader.decode(): Bytecode = Bytecode(readByteArray())
    }
}