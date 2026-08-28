package shuttle.client.compiler.instruction

import shuttle.client.compiler.references.ExportVariable
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LoadableVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.StorableVariable
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExportPush
import shuttle.instruction.ExportStore
import shuttle.instruction.ImportLoad
import shuttle.instruction.ImportPull
import shuttle.instruction.Instruction
import shuttle.instruction.LocalLoad
import shuttle.instruction.LocalStore

internal interface VariableInstructionResolver : InstructionResolver {

    class Load(private val variable: LoadableVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = when (variable) {
            is LocalVariable -> if (variable.isConstant) {
                ConstantLoad(variable.index)
            } else {
                LocalLoad(variable.index)
            }

            is ImportVariable<*, *> -> ImportLoad(variable.index)
        }
    }

    class Store(private val variable: StorableVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = when (variable) {
            is LocalVariable -> LocalStore(variable.index)
            is ExportVariable -> ExportStore(variable.index)
        }
    }

    class Pull(private val variable: ImportVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = ImportPull(variable.index)
    }

    class Push(private val variable: ExportVariable<*, *>) : VariableInstructionResolver {

        override fun IndexResolver.resolve(): Instruction = ExportPush(variable.index)
    }
}