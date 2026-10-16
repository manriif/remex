package shuttle.instruction

public sealed class MutexInstruction : Instruction()

// Pushes the handle of a new unlocked mutex.
public data object CreateMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexCreate

    internal object Codec : SelfInstructionCodec<CreateMutexInstruction>(CreateMutexInstruction)
}

// Pops a mutex handle and suspends until the current task holds it.
// The mutex is not reentrant, like a Kotlin Mutex.
public data object LockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexLock

    internal object Codec : SelfInstructionCodec<LockMutexInstruction>(LockMutexInstruction)
}

// Pops a mutex handle and releases it. Throws when the current task does not hold it.
public data object UnlockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexUnlock

    internal object Codec : SelfInstructionCodec<UnlockMutexInstruction>(UnlockMutexInstruction)
}
