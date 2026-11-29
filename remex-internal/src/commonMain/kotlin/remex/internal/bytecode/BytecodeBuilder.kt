package remex.internal.bytecode

import remex.internal.instruction.Instruction
import remex.internal.instruction.writeInstruction
import remex.utils.closeable.UnsafeCloseableScope

/**
 * Encodes the instructions that [Bytecode.build] adds, one after the other. The build closes it
 * once done, so a builder kept past its block fails.
 */
internal class BytecodeBuilder :
    Bytecode.Builder,
    UnsafeCloseableScope() {

    private val writer = BufferWriter()

    override fun addInstruction(instruction: Instruction) = notClosed {
        writer.writeInstruction(instruction)
    }

    /**
     * Returns the bytecode of the instructions added so far.
     */
    fun build(): Bytecode = notClosed {
        Bytecode(writer.toByteArray())
    }
}
