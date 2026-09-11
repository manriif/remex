package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.primitives.BitwiseOperation
import shuttle.instruction.BitwiseAndInstruction
import shuttle.instruction.BitwiseNotInstruction
import shuttle.instruction.BitwiseOrInstruction
import shuttle.instruction.BitwiseXorInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class BitwiseInstructionResolver(private val operation: BitwiseOperation) :
    InstructionResolver {

    override fun BlockMarkerResolver.resolve() = when (operation) {
        And -> BitwiseAndInstruction
        Not -> BitwiseNotInstruction
        Or -> BitwiseOrInstruction
        Xor -> BitwiseXorInstruction
    }
}