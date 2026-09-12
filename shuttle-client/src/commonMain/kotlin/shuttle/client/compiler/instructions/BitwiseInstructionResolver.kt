package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.operations.BitwiseOperation
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class BitwiseInstructionResolver(private val operator: BitwiseOperation) :
    InstructionResolver {

    override fun BlockMarkerResolver.resolve() = when (operator) {
        And -> AndBitwiseOperationInstruction
        Not -> NotBitwiseOperationInstruction
        Or -> OrBitwiseOperationInstruction
        Xor -> XorBitwiseOperationInstruction
    }
}