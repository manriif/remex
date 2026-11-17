package shuttle.client.compiler.block

import shuttle.instruction.AwaitTaskInstruction
import shuttle.instruction.AwaitTimeoutTaskInstruction
import shuttle.instruction.CloseResourceInstruction
import shuttle.instruction.CloseStreamInstruction
import shuttle.instruction.DelayDurationTimeInstruction
import shuttle.instruction.DelayTimeInstruction
import shuttle.instruction.EmitStreamInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.JoinTaskInstruction
import shuttle.instruction.LockMutexInstruction
import shuttle.instruction.NextStreamInstruction
import shuttle.instruction.OpenStreamInstruction
import shuttle.instruction.ToListInstruction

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
        NextStreamInstruction,
        CloseStreamInstruction,
        ToListInstruction,
        CloseResourceInstruction,
        is EmitStreamInstruction -> true

        else -> false
    }
