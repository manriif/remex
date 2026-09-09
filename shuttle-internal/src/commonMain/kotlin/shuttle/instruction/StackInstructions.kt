package shuttle.instruction

public sealed class StackInstruction: Instruction()

public data object DropInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Drop

    internal object Codec : SelfInstructionCodec<DropInstruction>(DropInstruction)
}