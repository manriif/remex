package shuttle.instruction

public sealed class StackInstruction: Instruction()

public data object DropStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Drop

    internal object Codec : SelfInstructionCodec<DropStackInstruction>(DropStackInstruction)
}

public data object DupStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Dup

    internal object Codec : SelfInstructionCodec<DupStackInstruction>(DupStackInstruction)
}