package shuttle.client.program.compile

import shuttle.instruction.Instruction

internal interface InstructionResolver : CompilerElement {

    fun ProgramCompiler.resolve(): Instruction
}