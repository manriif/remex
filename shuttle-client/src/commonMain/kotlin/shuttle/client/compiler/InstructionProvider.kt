package shuttle.client.compiler

import shuttle.instruction.Instruction

internal interface InstructionProvider {

    fun CompilationMetadata.resolve(): Instruction
}