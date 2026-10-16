package shuttle.instruction

public sealed class ConversionInstruction : Instruction()

public data object ByteConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToByte

    internal object Codec :
        SelfInstructionCodec<ByteConversionInstruction>(ByteConversionInstruction)
}

public data object ShortConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToShort

    internal object Codec :
        SelfInstructionCodec<ShortConversionInstruction>(ShortConversionInstruction)
}

public data object IntConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToInt

    internal object Codec :
        SelfInstructionCodec<IntConversionInstruction>(IntConversionInstruction)
}

public data object LongConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToLong

    internal object Codec :
        SelfInstructionCodec<LongConversionInstruction>(LongConversionInstruction)
}

public data object FloatConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToFloat

    internal object Codec :
        SelfInstructionCodec<FloatConversionInstruction>(FloatConversionInstruction)
}

public data object DoubleConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToDouble

    internal object Codec :
        SelfInstructionCodec<DoubleConversionInstruction>(DoubleConversionInstruction)
}


public data object CharConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToChar

    internal object Codec :
        SelfInstructionCodec<CharConversionInstruction>(CharConversionInstruction)
}

public data object StringConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToString

    internal object Codec :
        SelfInstructionCodec<StringConversionInstruction>(StringConversionInstruction)
}
