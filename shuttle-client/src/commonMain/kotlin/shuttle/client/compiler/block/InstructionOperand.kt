package shuttle.client.compiler.block

import shuttle.internal.instruction.Instruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class InstructionOperand(val instruction: Instruction): Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(instruction)
    }

    companion object {

        fun Instruction.toOperand(): Operand = InstructionOperand(this)
    }
}