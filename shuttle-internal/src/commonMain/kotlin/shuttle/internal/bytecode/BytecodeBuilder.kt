package shuttle.internal.bytecode

import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.writeInstruction
import shuttle.utils.closeable.UnsafeCloseableScope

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
