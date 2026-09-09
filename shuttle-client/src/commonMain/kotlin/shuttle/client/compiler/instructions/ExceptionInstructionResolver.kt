package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.exception.CatchableImpl
import shuttle.instruction.ExceptionCatchInstruction
import shuttle.instruction.ExceptionCheckBuiltinInstruction
import shuttle.instruction.ExceptionCheckProxyInstruction
import shuttle.instruction.ExceptionThrowInstruction
import kotlin.jvm.JvmInline

internal interface ExceptionInstructionResolver : InstructionResolver {

    @JvmInline
    value class Catch(private val handle: BlockMarker) : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = ExceptionCatchInstruction(handle.index)
    }

    data object Throw : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = ExceptionThrowInstruction
    }

    @JvmInline
    value class Check(private val catchable: CatchableImpl) : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = if (catchable.isBuiltin) {
            ExceptionCheckBuiltinInstruction(catchable.identifier)
        } else {
            ExceptionCheckProxyInstruction(catchable.identifier)
        }
    }
}