package shuttle.client.compiler.instructions

import shuttle.instruction.CallBuiltinFunction
import shuttle.instruction.CallProxyFunction

internal interface CallInstructionResolver : InstructionResolver {

    class Function(
        private val identifier: Short,
        private val isBuiltin: Boolean
    ) : CallInstructionResolver {

        override fun SymbolResolver.resolve() = if (isBuiltin) {
            CallBuiltinFunction(identifier)
        } else {
            CallProxyFunction(identifier)
        }
    }
}