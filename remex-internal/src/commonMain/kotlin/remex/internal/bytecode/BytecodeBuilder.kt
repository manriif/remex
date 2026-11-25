package remex.internal.bytecode

import remex.internal.instruction.Instruction
import remex.internal.instruction.writeInstruction
import remex.utils.closeable.UnsafeCloseableScope

internal class BytecodeBuilder:
    Bytecode.Builder,
    UnsafeCloseableScope() {

    private val writer = BufferWriter()

    override fun addInstruction(instruction: Instruction) = notClosed {
        writer.writeInstruction(instruction)
    }

    fun build(): Bytecode = notClosed {
        Bytecode(writer.toByteArray())
    }
}
