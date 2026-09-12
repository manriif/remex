package shuttle.instruction

public sealed class OperationInstruction : Instruction()

public sealed class BitwiseOperationInstruction : OperationInstruction()

///////////////////////////////////////////////////////////////////////////
// Bitwise logical
///////////////////////////////////////////////////////////////////////////

public data object AndBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.And

    internal object Codec :
        SelfInstructionCodec<AndBitwiseOperationInstruction>(AndBitwiseOperationInstruction)
}

public data object OrBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Or

    internal object Codec :
        SelfInstructionCodec<OrBitwiseOperationInstruction>(OrBitwiseOperationInstruction)
}

public data object XorBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Xor

    internal object Codec :
        SelfInstructionCodec<XorBitwiseOperationInstruction>(XorBitwiseOperationInstruction)
}

public data object NotBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Not

    internal object Codec :
        SelfInstructionCodec<NotBitwiseOperationInstruction>(NotBitwiseOperationInstruction)
}

public sealed class ShiftBitwiseOperationInstruction(public val amount: Short):
    BitwiseOperationInstruction() {


}

public class LeftShiftBitwiseOperation(amount: Short): ShiftBitwiseOperationInstruction(amount) {

    override val instructionId: InstructionId
        get() = LeftShift
}