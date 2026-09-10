package shuttle.instruction

public sealed class BitwiseInstruction : Instruction()

public data object BitwiseAndInstruction : BitwiseInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.BitwiseAnd

    internal object Codec : SelfInstructionCodec<BitwiseAndInstruction>(BitwiseAndInstruction)
}

public data object BitwiseOrInstruction : BitwiseInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.BitwiseOr

    internal object Codec : SelfInstructionCodec<BitwiseOrInstruction>(BitwiseOrInstruction)
}

public data object BitwiseXorInstruction : BitwiseInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.BitwiseXor

    internal object Codec : SelfInstructionCodec<BitwiseXorInstruction>(BitwiseXorInstruction)
}

public data object BitwiseNotInstruction : BitwiseInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.BitwiseNot

    internal object Codec : SelfInstructionCodec<BitwiseNotInstruction>(BitwiseNotInstruction)
}