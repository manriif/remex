package shuttle.instruction

import shuttle.bytecode.Symbols

public sealed class MutexInstruction : Instruction()

/**
 * Pushes the handle of a new unlocked mutex.
 */
public data object CreateMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexCreate

    override fun toString(symbols: Symbols?): String =
        format("Create a mutex")

    internal object Codec : SelfInstructionCodec<CreateMutexInstruction>(CreateMutexInstruction)
}

/**
 * Pops a mutex handle and suspends until the current task holds it.
 * The mutex is not reentrant, like a Kotlin Mutex.
 */
public data object LockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexLock

    override fun toString(symbols: Symbols?): String =
        format("Lock the mutex")

    internal object Codec : SelfInstructionCodec<LockMutexInstruction>(LockMutexInstruction)
}

/**
 * Pops a mutex handle and releases it. Throws when the current task does not hold it.
 */
public data object UnlockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexUnlock

    override fun toString(symbols: Symbols?): String =
        format("Unlock the mutex")

    internal object Codec : SelfInstructionCodec<UnlockMutexInstruction>(UnlockMutexInstruction)
}
