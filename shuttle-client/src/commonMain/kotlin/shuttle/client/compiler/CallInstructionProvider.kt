package shuttle.client.compiler

import shuttle.instruction.Instruction
import shuttle.instruction.CallFunction
import shuttle.instruction.CallProgram
import shuttle.instruction.FunctionScope

internal interface CallInstructionProvider : InstructionProvider {

    class Function(
        private val scope: FunctionScope,
        private val identifier: Short
    ) : CallInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction = CallFunction(scope, identifier)
    }

    class Program(private val identifier: Short) : CallInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction = CallProgram(identifier)
    }
}