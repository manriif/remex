package shuttle.instruction

public sealed class RuntimeInstruction : Instruction()

public data object Abort : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Abort

    internal object Codec : SelfInstructionCodec<Abort>(Abort)
}

public data object Return : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Return

    internal object Codec : SelfInstructionCodec<Return>(Return)
}