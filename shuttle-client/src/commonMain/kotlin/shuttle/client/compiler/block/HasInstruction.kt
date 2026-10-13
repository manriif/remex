package shuttle.client.compiler.block

import shuttle.instruction.Instruction

internal interface HasInstruction {

    val instruction: Instruction
}