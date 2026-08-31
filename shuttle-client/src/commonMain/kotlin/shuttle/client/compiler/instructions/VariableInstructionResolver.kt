package shuttle.client.compiler.instructions

import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.Variable
import shuttle.instruction.ExportPush
import shuttle.instruction.ImportPull
import kotlin.jvm.JvmInline

internal interface VariableInstructionResolver : InstructionResolver {

    @JvmInline
    value class Load(private val variable: Variable.Loadable<*, *>) : VariableInstructionResolver {

        override fun SymbolResolver.resolve() = variable.run { loadInstruction(index) }
    }

    @JvmInline
    value class Store(private val variable: Variable.Storable<*, *>) : VariableInstructionResolver {

        override fun SymbolResolver.resolve() = variable.run { storeInstruction(index) }
    }

    @JvmInline
    value class Pull(private val variable: ImportedVariable<*, *>) : VariableInstructionResolver {

        override fun SymbolResolver.resolve() = ImportPull(variable.index)
    }

    @JvmInline
    value class Push(private val variable: ExportedVariable<*, *>) : VariableInstructionResolver {

        override fun SymbolResolver.resolve() = ExportPush(variable.index)
    }
}