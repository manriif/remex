package shuttle.client.compiler.instruction

import shuttle.instruction.Instruction
import shuttle.instruction.CallBuiltinFunction
import shuttle.instruction.CallProxyFunction

internal interface CallInstructionResolver : InstructionResolver {

    class Function(
        private val identifier: Short,
        private val isBuiltin: Boolean
    ) : CallInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = if (isBuiltin) {
            CallBuiltinFunction(identifier)
        } else {
            CallProxyFunction(identifier)
        }
    }
}