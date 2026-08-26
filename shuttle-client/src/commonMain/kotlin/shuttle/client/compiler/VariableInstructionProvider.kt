package shuttle.client.compiler

import shuttle.client.reference.ExportVariable
import shuttle.client.reference.ExternalVariable
import shuttle.client.reference.ImportVariable
import shuttle.client.reference.LocalVariable
import shuttle.client.reference.Variable
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExternalExport
import shuttle.instruction.ExternalImport
import shuttle.instruction.ExternalLoad
import shuttle.instruction.ExternalStore
import shuttle.instruction.Instruction
import shuttle.instruction.LocalLoad
import shuttle.instruction.LocalStore

internal interface VariableInstructionProvider : InstructionProvider {

    class Load<T>(private val variable: Variable<T>) : VariableInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction = when (variable) {
            is LocalVariable -> if (variable.isConstant) {
                ConstantLoad(variable.index)
            } else {
                LocalLoad(variable.index)
            }

            is ExternalVariable -> ExternalLoad(variable.index)
        }
    }

    class Store<T>(private val variable: Variable<T>) : VariableInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction = when (variable) {
            is LocalVariable -> LocalStore(variable.index)
            is ExternalVariable -> ExternalStore(variable.index)
        }
    }

    class Import(private val variable: ImportVariable<*, *>) : VariableInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction =
            ExternalImport(variable.index)
    }

    class Export(private val variable: ExportVariable<*, *>) : VariableInstructionProvider {

        override fun CompilationMetadata.resolve(): Instruction =
            ExternalExport(variable.index)
    }
}