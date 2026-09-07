package shuttle.client.compiler.instructions

import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.WritableVariable
import shuttle.instruction.ExportPush
import shuttle.instruction.ImportPull
import kotlin.jvm.JvmInline

internal interface VariableInstructionResolver : InstructionResolver {

    @JvmInline
    value class Load(private val variable: ReadableVariable<*>) : VariableInstructionResolver {

        override fun MarkerResolver.resolve() = variable.loadInstruction()
    }

    @JvmInline
    value class Store(private val variable: WritableVariable<*>) : VariableInstructionResolver {

        override fun MarkerResolver.resolve() = variable.storeInstruction()
    }

    @JvmInline
    value class Pull(private val variable: ImportedVariable<*>) : VariableInstructionResolver {

        override fun MarkerResolver.resolve() = ImportPull(variable.index)
    }

    @JvmInline
    value class Push(private val variable: ExportedVariable<*>) : VariableInstructionResolver {

        override fun MarkerResolver.resolve() = ExportPush(variable.index)
    }
}