package remex.internal.bytecode

import remex.internal.codec.Decoder
import remex.internal.codec.Encoder
import remex.internal.instruction.Instruction
import remex.internal.instruction.readInstruction
import remex.transport.Reader
import remex.transport.Writer
import kotlin.jvm.JvmInline

@Suppress("ArrayInDataClass")
@JvmInline
public value class Bytecode(private val code: ByteArray) {

    public val size: Int
        get() = code.size

    public fun instructions(): Sequence<Instruction> = sequence {
        val reader = BufferReader(code)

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