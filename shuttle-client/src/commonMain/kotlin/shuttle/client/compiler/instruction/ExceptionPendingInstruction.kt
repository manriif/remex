package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.block.Label
import shuttle.client.dsl.flow.Catchable
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.CatchLeaveExceptionInstruction
import shuttle.instruction.CheckExceptionInstruction
import shuttle.instruction.ThrowExceptionInstruction
import kotlin.jvm.JvmInline

internal interface ExceptionPendingInstruction : PendingInstruction {

    @JvmInline
    value class CatchEnter(private val finally: Label) : ExceptionPendingInstruction {

        override fun BlockMarkerResolver.resolve() = CatchEnterExceptionInstruction(finally.index)
    }

    @JvmInline
    value class CatchLeave(private val handle: Label) : ExceptionPendingInstruction {

        override fun BlockMarkerResolver.resolve() = CatchLeaveExceptionInstruction(handle.index)
    }

    data class Check(private val catchable: Catchable) : ExceptionPendingInstruction {

        override fun BlockMarkerResolver.resolve() =
            CheckExceptionInstruction(catchable.namespace, catchable.identifier)
    }

    data object Throw : ExceptionPendingInstruction {

        override fun BlockMarkerResolver.resolve() = ThrowExceptionInstruction
    }
}