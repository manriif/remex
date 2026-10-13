package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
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

        override fun BlockLabelResolver.resolve() = CatchEnterExceptionInstruction(finally.index)
    }

    @JvmInline
    value class CatchLeave(private val handle: Label) : ExceptionPendingInstruction {

        override fun BlockLabelResolver.resolve() = CatchLeaveExceptionInstruction(handle.index)
    }

    data class Check(private val catchable: Catchable) : ExceptionPendingInstruction {

        override fun BlockLabelResolver.resolve() =
            CheckExceptionInstruction(catchable.namespace, catchable.identifier)
    }

    data object Throw : ExceptionPendingInstruction {

        override fun BlockLabelResolver.resolve() = ThrowExceptionInstruction
    }
}