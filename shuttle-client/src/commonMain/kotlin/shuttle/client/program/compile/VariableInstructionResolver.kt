package shuttle.client.program.compile

import shuttle.client.program.variable.ExportVariable
import shuttle.client.program.variable.ExternalVariable
import shuttle.client.program.variable.ImportVariable
import shuttle.client.program.variable.LocalVariable
import shuttle.client.program.variable.VariableImpl
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExternalExport
import shuttle.instruction.ExternalImport
import shuttle.instruction.ExternalLoad
import shuttle.instruction.ExternalStore
import shuttle.instruction.Instruction
import shuttle.instruction.LocalLoad
import shuttle.instruction.LocalStore

internal interface VariableInstructionResolver : InstructionResolver {

    class Load<T>(private val variable: VariableImpl<T>) : VariableInstructionResolver {

        override fun ProgramCompiler.resolve(): Instruction = when (variable) {
            is LocalVariable -> if (variable.isConstant) {
                ConstantLoad(variable.index)
            } else {
                LocalLoad(variable.index)
            }

            is ExternalVariable -> ExternalLoad(variable.index)
        }
    }

    class Store<T>(private val variable: VariableImpl<T>) : VariableInstructionResolver {

        override fun ProgramCompiler.resolve(): Instruction = when (variable) {
            is LocalVariable -> LocalStore(variable.index)
            is ExternalVariable -> ExternalStore(variable.index)
        }
    }

    class Import(private val variable: ImportVariable<*, *>) : VariableInstructionResolver {

        override fun ProgramCompiler.resolve(): Instruction =
            ExternalImport(variable.index)
    }

    class Export(private val variable: ExportVariable<*, *>) : VariableInstructionResolver {

        override fun ProgramCompiler.resolve(): Instruction =
            ExternalExport(variable.index)
    }
}