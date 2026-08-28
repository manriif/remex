package shuttle.client.compiler.instruction

import shuttle.instruction.Instruction

internal interface InstructionResolver {

    fun IndexResolver.resolve(): Instruction
}