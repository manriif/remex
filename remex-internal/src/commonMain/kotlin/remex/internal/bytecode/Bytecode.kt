package remex.internal.bytecode

import remex.internal.codec.Codec
import remex.internal.instruction.Instruction
import remex.internal.instruction.readInstruction
import remex.transport.Reader
import remex.transport.Writer
import kotlin.jvm.JvmInline

/**
 * The instructions of a program, encoded.
 */
@Suppress("ArrayInDataClass")
@JvmInline
public value class Bytecode(private val code: ByteArray) {

    /**
     * The number of bytes of the bytecode.
     */
    public val size: Int
        get() = code.size

    /**
     * Decodes the instructions in order.
     *
     * @throws InvalidBytecodeException if an instruction is unknown, has an invalid operand, or is
     * cut short by the end of the bytes
     */
    public fun instructions(): Sequence<Instruction> = sequence {
        val reader = BufferReader(code)

        while (reader.hasRemaining) {
            yield(
                try {
                    reader.readInstruction()
                } catch (cause: Throwable) {
                    throw InvalidBytecodeException("Invalid instruction: ${cause.message}", cause)
                }
            )
        }
    }

    override fun toString(): String = code.contentToString()

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Adds instructions to a bytecode that it builds.
     */
    public interface Builder {

        /**
         * Adds [instruction] after the previous ones.
         */
        public fun addInstruction(instruction: Instruction)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<Bytecode> {

        /**
         * Builds the bytecode of a program with [block]. Programs carry no version, since the
         * handshake checks the protocol once per session.
         */
        public fun build(block: Builder.() -> Unit): Bytecode = BytecodeBuilder().use { builder ->
            builder.apply(block).build()
        }

        override fun Writer.encode(value: Bytecode): Unit = writeByteArray(value.code)

        override fun Reader.decode(): Bytecode = Bytecode(readByteArray())
    }
}