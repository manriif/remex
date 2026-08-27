package shuttle.client.compiler.resolvers

import shuttle.instruction.Instruction

internal interface InstructionResolver {

    fun IndexResolver.resolve(): Instruction
}