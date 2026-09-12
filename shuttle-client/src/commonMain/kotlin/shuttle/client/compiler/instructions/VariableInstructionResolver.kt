package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.WritableVariable
import shuttle.instruction.PushVariableInstruction
import shuttle.instruction.PullVariableInstruction
import kotlin.jvm.JvmInline

internal interface VariableInstructionResolver : InstructionResolver {

    @JvmInline
    value class Load(private val variable: ReadableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = variable.loadInstruction()
    }

    @JvmInline
    value class Store(private val variable: WritableVariable<*>) : VariableInstructionResolver {

        override fun BlockMarkerResolver.resolve() = variable.storeInstruction()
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