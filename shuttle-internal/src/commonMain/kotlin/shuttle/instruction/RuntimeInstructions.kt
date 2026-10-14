package shuttle.instruction

public sealed class RuntimeInstruction : Instruction()

/**
 * Aborts the program.
 *
 * Pops the result code, which is an integer.
 */
public data object AbortRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Abort

    internal object Codec : SelfInstructionCodec<AbortRuntimeInstruction>(AbortRuntimeInstruction)
}

public data object RequireNotNullRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = RequireNotNull

    internal object Codec :
        SelfInstructionCodec<RequireNotNullRuntimeInstruction>(RequireNotNullRuntimeInstruction)
}
