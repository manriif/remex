package shuttle.instruction

public sealed class RuntimeInstruction : Instruction()

public data object AbortRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Abort

    internal object Codec : SelfInstructionCodec<AbortRuntimeInstruction>(AbortRuntimeInstruction)
}