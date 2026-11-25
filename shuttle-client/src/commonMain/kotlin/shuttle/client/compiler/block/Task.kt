package shuttle.client.compiler.block

import shuttle.internal.instruction.AwaitTaskInstruction
import shuttle.internal.instruction.AwaitTimeoutTaskInstruction
import shuttle.internal.instruction.CloseResourceInstruction
import shuttle.internal.instruction.CloseStreamInstruction
import shuttle.internal.instruction.DelayDurationTimeInstruction
import shuttle.internal.instruction.DelayTimeInstruction
import shuttle.internal.instruction.EmitStreamInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.JoinTaskInstruction
import shuttle.internal.instruction.LockMutexInstruction
import shuttle.internal.instruction.NextStreamInstruction
import shuttle.internal.instruction.OpenStreamInstruction
import shuttle.internal.instruction.ToListInstruction

// A task that may not suspend is the body of a lambda that is not suspend, which its caller runs
// without suspending. The tasks it launches may.
internal class Task(private val name: String, val suspending: Boolean = true) {

    // Whether the task holds a suspending instruction.
    var suspends: Boolean = false
        private set

    // Like Kotlin, a suspend call needs a context that may suspend.
    fun checkSuspending(message: () -> String) {
        check(suspending, message)
        suspends = true
    }

    override fun toString(): String = name
}

// The instructions the server runs suspending: waits, locks, delays and streams.
internal val Instruction.suspends: Boolean
    get() = when (this) {
        JoinTaskInstruction,
        AwaitTaskInstruction,
        AwaitTimeoutTaskInstruction,
        LockMutexInstruction,
        DelayTimeInstruction,
        DelayDurationTimeInstruction,
        OpenStreamInstruction,
        CloseStreamInstruction,
        ToListInstruction,
        CloseResourceInstruction,
        is NextStreamInstruction,
        is EmitStreamInstruction -> true

        else -> false
    }
