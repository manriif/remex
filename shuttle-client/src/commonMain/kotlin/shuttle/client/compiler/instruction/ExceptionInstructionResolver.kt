package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.controlflow.exception.CatchableImpl
import shuttle.instruction.BuiltinCheckExceptionInstruction
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.CatchLeaveExceptionInstruction
import shuttle.instruction.ProxyCheckExceptionInstruction
import shuttle.instruction.ThrowExceptionInstruction
import kotlin.jvm.JvmInline

internal interface ExceptionInstructionResolver : InstructionResolver {

    @JvmInline
    value class CatchEnter(private val finally: BlockMarker) : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = CatchEnterExceptionInstruction(finally.index)
    }

    @JvmInline
    value class CatchLeave(private val handle: BlockMarker) : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = CatchLeaveExceptionInstruction(handle.index)
    }

    data object Throw : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = ThrowExceptionInstruction
    }

    @JvmInline
    value class Check(private val catchable: CatchableImpl) : ExceptionInstructionResolver {

        override fun BlockMarkerResolver.resolve() = if (catchable.isBuiltin) {
            BuiltinCheckExceptionInstruction(catchable.identifier)
        } else {
            ProxyCheckExceptionInstruction(catchable.identifier)
        }
    }
}