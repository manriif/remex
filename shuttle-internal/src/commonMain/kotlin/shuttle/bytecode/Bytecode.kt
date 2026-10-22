package shuttle.bytecode

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.Instruction
import shuttle.instruction.readInstruction
import kotlin.jvm.JvmInline

@Suppress("ArrayInDataClass")
@JvmInline
public value class Bytecode(private val code: ByteArray) {

    public val size: Int
        get() = code.size

    public fun header(): Header = Reader(code).run {
        Header(version = readShort())
    }

    public fun instructions(): Sequence<Instruction> = sequence {
        val reader = Reader(code)
        val _ = reader.readShort() // Version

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
    // Header
    ///////////////////////////////////////////////////////////////////////////

    public data class Header(
        val version: Short
    )

    ///////////////////////////////////////////////////////////////////////////
    // Reader
    ///////////////////////////////////////////////////////////////////////////

    private class Reader(private val buffer: ByteArray) : BufferReader {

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

        public val Version: Short by lazy {
            // TODO Determine the bytecode versioning scheme
            1
        }

        public fun build(
            version: Short = Version,
            block: Builder.() -> Unit
        ): Bytecode = BytecodeBuilder().use { builder ->
            val header = Header(version = version)
            builder.writeHeader(header)
            builder.apply(block).build()
        }

        override fun Encoder.Scope.encode(value: Bytecode): Unit = encodeByteArray(value.code)

        override fun Decoder.Scope.decode(): Bytecode = Bytecode(decodeByteArray())
    }
}