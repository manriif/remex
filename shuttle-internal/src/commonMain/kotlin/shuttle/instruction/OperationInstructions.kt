package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class OperationInstruction : Instruction()

///////////////////////////////////////////////////////////////////////////
// Arithmetic
///////////////////////////////////////////////////////////////////////////

public sealed class ArithmeticOperationInstruction : OperationInstruction()

public data object AddArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Add

    internal object Codec :
        SelfInstructionCodec<AddArithmeticOperationInstruction>(AddArithmeticOperationInstruction)
}

public data object SubArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Sub

    internal object Codec :
        SelfInstructionCodec<SubArithmeticOperationInstruction>(SubArithmeticOperationInstruction)
}

public data object MulArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Mul

    internal object Codec :
        SelfInstructionCodec<MulArithmeticOperationInstruction>(MulArithmeticOperationInstruction)
}

public data object DivArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Div

    internal object Codec :
        SelfInstructionCodec<DivArithmeticOperationInstruction>(DivArithmeticOperationInstruction)
}

public data object RemArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Rem

    internal object Codec :
        SelfInstructionCodec<RemArithmeticOperationInstruction>(RemArithmeticOperationInstruction)
}

public data object NegArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Neg

    internal object Codec :
        SelfInstructionCodec<NegArithmeticOperationInstruction>(NegArithmeticOperationInstruction)
}

public data object IncArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Inc

    internal object Codec :
        SelfInstructionCodec<IncArithmeticOperationInstruction>(IncArithmeticOperationInstruction)
}

public data object DecArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Dec

    internal object Codec :
        SelfInstructionCodec<DecArithmeticOperationInstruction>(DecArithmeticOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Bitwise
///////////////////////////////////////////////////////////////////////////

public sealed class BitwiseOperationInstruction : OperationInstruction()

public data object AndBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = And

    internal object Codec :
        SelfInstructionCodec<AndBitwiseOperationInstruction>(AndBitwiseOperationInstruction)
}

public data object OrBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Or

    internal object Codec :
        SelfInstructionCodec<OrBitwiseOperationInstruction>(OrBitwiseOperationInstruction)
}

public data object XorBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Xor

    internal object Codec :
        SelfInstructionCodec<XorBitwiseOperationInstruction>(XorBitwiseOperationInstruction)
}

public data object NotBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Not

    internal object Codec :
        SelfInstructionCodec<NotBitwiseOperationInstruction>(NotBitwiseOperationInstruction)
}

public data object ShlShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Shl

    internal object Codec : SelfInstructionCodec<ShlShiftBitwiseOperationInstruction>(
        ShlShiftBitwiseOperationInstruction
    )
}

public data object ShrShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Shr

    internal object Codec : SelfInstructionCodec<ShrShiftBitwiseOperationInstruction>(
        ShrShiftBitwiseOperationInstruction
    )
}

public data object UshrShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Ushr

    internal object Codec : SelfInstructionCodec<UshrShiftBitwiseOperationInstruction>(
        UshrShiftBitwiseOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Comparison
///////////////////////////////////////////////////////////////////////////

public sealed class ComparisonOperationInstruction : OperationInstruction()

public data object EqComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Eq

    internal object Codec :
        SelfInstructionCodec<EqComparisonOperationInstruction>(EqComparisonOperationInstruction)
}

public data object NeqComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Neq

    internal object Codec :
        SelfInstructionCodec<NeqComparisonOperationInstruction>(NeqComparisonOperationInstruction)
}

public data object LtComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Lt

    internal object Codec :
        SelfInstructionCodec<LtComparisonOperationInstruction>(LtComparisonOperationInstruction)
}

public data object LteComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Lte

    internal object Codec :
        SelfInstructionCodec<LteComparisonOperationInstruction>(LteComparisonOperationInstruction)
}

public data object GtComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Gt

    internal object Codec :
        SelfInstructionCodec<GtComparisonOperationInstruction>(GtComparisonOperationInstruction)
}

public data object GteComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Gte

    internal object Codec :
        SelfInstructionCodec<GteComparisonOperationInstruction>(GteComparisonOperationInstruction)
}

public data object ContainsComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Contains

    internal object Codec : SelfInstructionCodec<ContainsComparisonOperationInstruction>(
        ContainsComparisonOperationInstruction
    )
}

/**
 * Same as [ContainsComparisonOperationInstruction] with an exclusive end.
 */
public data object ContainsUntilComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = ContainsUntil

    internal object Codec : SelfInstructionCodec<ContainsUntilComparisonOperationInstruction>(
        ContainsUntilComparisonOperationInstruction
    )
}

public data object IsNullComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = IsNull

    internal object Codec : SelfInstructionCodec<IsNullComparisonOperationInstruction>(
        IsNullComparisonOperationInstruction
    )
}

public data object IsNotNullComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = IsNotNull

    internal object Codec : SelfInstructionCodec<IsNotNullComparisonOperationInstruction>(
        IsNotNullComparisonOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Logical
///////////////////////////////////////////////////////////////////////////

public sealed class LogicalOperationInstruction : OperationInstruction()

public data object AndLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalAnd

    internal object Codec :
        SelfInstructionCodec<AndLogicalOperationInstruction>(AndLogicalOperationInstruction)
}

public data object OrLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalOr

    internal object Codec :
        SelfInstructionCodec<OrLogicalOperationInstruction>(OrLogicalOperationInstruction)
}

public data object NotLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalNot

    internal object Codec :
        SelfInstructionCodec<NotLogicalOperationInstruction>(NotLogicalOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Progression
///////////////////////////////////////////////////////////////////////////

public data object ProgressionOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Progression

    internal object Codec :
        SelfInstructionCodec<ProgressionOperationInstruction>(ProgressionOperationInstruction)
}

public data object ProgressionUntilOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionUntil

    internal object Codec : SelfInstructionCodec<ProgressionUntilOperationInstruction>(
        ProgressionUntilOperationInstruction
    )
}

public data object ProgressionDownToOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionDownTo

    internal object Codec : SelfInstructionCodec<ProgressionDownToOperationInstruction>(
        ProgressionDownToOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Size
///////////////////////////////////////////////////////////////////////////

public data object SizeOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Size

    internal object Codec :
        SelfInstructionCodec<SizeOperationInstruction>(SizeOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Get
///////////////////////////////////////////////////////////////////////////

public data object GetOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Get

    internal object Codec :
        SelfInstructionCodec<GetOperationInstruction>(GetOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

public data class ContainsStringOperationInstruction(public val ignoreCase: Boolean) : OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringContains

    internal object Codec : InstructionCodec<ContainsStringOperationInstruction> {

        override fun BufferWriter.write(value: ContainsStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): ContainsStringOperationInstruction =
            ContainsStringOperationInstruction(readByte() != 0.toByte())
    }
}

public data class StartsWithStringOperationInstruction(public val ignoreCase: Boolean) : OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringStartsWith

    internal object Codec : InstructionCodec<StartsWithStringOperationInstruction> {

        override fun BufferWriter.write(value: StartsWithStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): StartsWithStringOperationInstruction =
            StartsWithStringOperationInstruction(readByte() != 0.toByte())
    }
}

public data class EndsWithStringOperationInstruction(public val ignoreCase: Boolean) : OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringEndsWith

    internal object Codec : InstructionCodec<EndsWithStringOperationInstruction> {

        override fun BufferWriter.write(value: EndsWithStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): EndsWithStringOperationInstruction =
            EndsWithStringOperationInstruction(readByte() != 0.toByte())
    }
}
