package shuttle.client.compiler.resolvers

import shuttle.instruction.Instruction
import shuttle.instruction.CallFunction
import shuttle.instruction.CallProgram
import shuttle.instruction.FunctionScope

internal interface CallInstructionResolver : InstructionResolver {

    class Function(
        private val scope: FunctionScope,
        private val identifier: Short
    ) : CallInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = CallFunction(scope, identifier)
    }

    class Program(private val identifier: Short) : CallInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = CallProgram(identifier)
    }
}