package shuttle.client.compiler.instructions

import shuttle.instruction.Instruction

internal interface InstructionResolver {

    fun MarkerResolver.resolve(): Instruction
}