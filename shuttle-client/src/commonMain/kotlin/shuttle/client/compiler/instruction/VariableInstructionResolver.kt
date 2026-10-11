package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.InitializedVariable
import shuttle.client.compiler.variable.ReadableVariable
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.variable.WritableVariable
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.InitializedLoadVariableInstruction
import shuttle.instruction.InitializedStoreVariableInstruction
import shuttle.instruction.UninitializedLoadVariableInstruction
import shuttle.instruction.UninitializedPullVariableInstruction
import shuttle.instruction.UninitializedPushVariableInstruction
import shuttle.instruction.UninitializedStoreVariableInstruction
import kotlin.jvm.JvmInline

internal interface VariableInstructionResolver : InstructionResolver {

    @JvmInline
    value class Load(private val variable: ReadableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = when (variable) {
            is ConstantVariable -> ConstantLoadVariableInstruction(variable.index)
            is InitializedVariable -> InitializedLoadVariableInstruction(variable.index)
            is UninitializedVariable -> UninitializedLoadVariableInstruction(variable.index)
        }
    }

    @JvmInline
    value class Store(private val variable: WritableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = when (variable) {
            is InitializedVariable -> InitializedStoreVariableInstruction(variable.index)
            is UninitializedVariable -> UninitializedStoreVariableInstruction(variable.index)
        }
    }

    @JvmInline
    value class Pull(private val variable: UninitializedVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() =
            UninitializedPullVariableInstruction(variable.index)
    }

    @JvmInline
    value class Push(private val variable: UninitializedVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() =
            UninitializedPushVariableInstruction(variable.index)
    }
}