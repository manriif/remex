package shuttle.client.compiler.resolvers

import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.VariableImpl
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ImportLoad
import shuttle.instruction.ImportPull
import shuttle.instruction.ImportPush
import shuttle.instruction.ImportStore
import shuttle.instruction.Instruction
import shuttle.instruction.LocalLoad
import shuttle.instruction.LocalStore

internal interface VariableInstructionResolver : InstructionResolver {

    class Load<T>(private val variable: VariableImpl<T>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = when (variable) {
            is LocalVariable -> if (variable.isConstant) {
                ConstantLoad(variable.index)
            } else {
                LocalLoad(variable.index)
            }

            is ImportVariable<*, *> -> ImportLoad(variable.index)
        }
    }

    class Store<T>(private val variable: VariableImpl<T>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = when (variable) {
            is LocalVariable -> LocalStore(variable.index)
            is ImportVariable<*, *> -> ImportStore(variable.index)
        }
    }

    class Pull(private val variable: ImportVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = ImportPull(variable.index)
    }

    class Push(private val variable: ImportVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = ImportPush(variable.index)
    }
}