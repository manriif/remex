package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.reference.ConstantVariable
import shuttle.client.compiler.reference.ExportedVariable
import shuttle.client.compiler.reference.ImportedVariable
import shuttle.client.compiler.reference.InitializedVariable
import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.UninitializedVariable
import shuttle.client.compiler.reference.WritableVariable
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.ExportStoreVariableInstruction
import shuttle.instruction.ImportLoadVariableInstruction
import shuttle.instruction.InitializedLoadVariableInstruction
import shuttle.instruction.InitializedStoreVariableInstruction
import shuttle.instruction.PullVariableInstruction
import shuttle.instruction.PushVariableInstruction
import shuttle.instruction.UninitializedLoadVariableInstruction
import shuttle.instruction.UninitializedStoreVariableInstruction
import kotlin.jvm.JvmInline

internal interface VariableInstructionResolver : InstructionResolver {

    @JvmInline
    value class Load(private val variable: ReadableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = when (variable) {
            is ConstantVariable -> ConstantLoadVariableInstruction(variable.index)
            is ImportedVariable -> ImportLoadVariableInstruction(variable.index)
            is InitializedVariable -> InitializedLoadVariableInstruction(variable.index)
            is UninitializedVariable -> UninitializedLoadVariableInstruction(variable.index)
        }
    }

    @JvmInline
    value class Store(private val variable: WritableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = when (variable) {
            is ExportedVariable -> ExportStoreVariableInstruction(variable.index)
            is InitializedVariable -> InitializedStoreVariableInstruction(variable.index)
            is UninitializedVariable -> UninitializedStoreVariableInstruction(variable.index)
        }
    }

    @JvmInline
    value class Pull(private val variable: ImportedVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = PullVariableInstruction(variable.index)
    }

    @JvmInline
    value class Push(private val variable: ExportedVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = PushVariableInstruction(variable.index)
    }
}