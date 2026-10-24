package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class OperationInstruction : Instruction()

///////////////////////////////////////////////////////////////////////////
// Arithmetic
///////////////////////////////////////////////////////////////////////////

public sealed class ArithmeticOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes their sum.
 * A String on the left concatenates, like Kotlin String.plus(Any?).
 */
public data object AddArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Add

    override fun toString(symbols: Symbols?): String =
        format("Add")

    internal object Codec :
        SelfInstructionCodec<AddArithmeticOperationInstruction>(AddArithmeticOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes their difference.
 */
public data object SubArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Sub

    override fun toString(symbols: Symbols?): String =
        format("Subtract")

    internal object Codec :
        SelfInstructionCodec<SubArithmeticOperationInstruction>(SubArithmeticOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes their product.
 */
public data object MulArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Mul

    override fun toString(symbols: Symbols?): String =
        format("Multiply")

    internal object Codec :
        SelfInstructionCodec<MulArithmeticOperationInstruction>(MulArithmeticOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes their quotient.
 */
public data object DivArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Div

    override fun toString(symbols: Symbols?): String =
        format("Divide")

    internal object Codec :
        SelfInstructionCodec<DivArithmeticOperationInstruction>(DivArithmeticOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes the remainder of their division.
 */
public data object RemArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Rem

    override fun toString(symbols: Symbols?): String =
        format("Compute the remainder")

    internal object Codec :
        SelfInstructionCodec<RemArithmeticOperationInstruction>(RemArithmeticOperationInstruction)
}

/**
 * Pops a value and pushes its negation.
 */
public data object NegArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Neg

    override fun toString(symbols: Symbols?): String =
        format("Negate")

    internal object Codec :
        SelfInstructionCodec<NegArithmeticOperationInstruction>(NegArithmeticOperationInstruction)
}

/**
 * Pops a value and pushes it plus one.
 */
public data object IncArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Inc

    override fun toString(symbols: Symbols?): String =
        format("Increment")

    internal object Codec :
        SelfInstructionCodec<IncArithmeticOperationInstruction>(IncArithmeticOperationInstruction)
}

/**
 * Pops a value and pushes it minus one.
 */
public data object DecArithmeticOperationInstruction : ArithmeticOperationInstruction() {

    override val instructionId: InstructionId
        get() = Dec

    override fun toString(symbols: Symbols?): String =
        format("Decrement")

    internal object Codec :
        SelfInstructionCodec<DecArithmeticOperationInstruction>(DecArithmeticOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Bitwise
///////////////////////////////////////////////////////////////////////////

public sealed class BitwiseOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes their bitwise and.
 */
public data object AndBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = And

    override fun toString(symbols: Symbols?): String =
        format("Bitwise and")

    internal object Codec :
        SelfInstructionCodec<AndBitwiseOperationInstruction>(AndBitwiseOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes their bitwise or.
 */
public data object OrBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Or

    override fun toString(symbols: Symbols?): String =
        format("Bitwise or")

    internal object Codec :
        SelfInstructionCodec<OrBitwiseOperationInstruction>(OrBitwiseOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes their bitwise xor.
 */
public data object XorBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Xor

    override fun toString(symbols: Symbols?): String =
        format("Bitwise xor")

    internal object Codec :
        SelfInstructionCodec<XorBitwiseOperationInstruction>(XorBitwiseOperationInstruction)
}

/**
 * Pops a value and pushes its bitwise inversion.
 */
public data object NotBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Not

    override fun toString(symbols: Symbols?): String =
        format("Bitwise inversion")

    internal object Codec :
        SelfInstructionCodec<NotBitwiseOperationInstruction>(NotBitwiseOperationInstruction)
}

/**
 * Pops the bit count, then the value, and pushes the value shifted left, like Kotlin shl.
 */
public data object ShlShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Shl

    override fun toString(symbols: Symbols?): String =
        format("Shift left")

    internal object Codec : SelfInstructionCodec<ShlShiftBitwiseOperationInstruction>(
        ShlShiftBitwiseOperationInstruction
    )
}

/**
 * Pops the bit count, then the value, and pushes the value shifted right with its sign.
 * Like Kotlin shr.
 */
public data object ShrShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Shr

    override fun toString(symbols: Symbols?): String =
        format("Shift right")

    internal object Codec : SelfInstructionCodec<ShrShiftBitwiseOperationInstruction>(
        ShrShiftBitwiseOperationInstruction
    )
}

/**
 * Pops the bit count, then the value, and pushes the value shifted right with zeros.
 * Like Kotlin ushr.
 */
public data object UshrShiftBitwiseOperationInstruction : BitwiseOperationInstruction() {

    override val instructionId: InstructionId
        get() = Ushr

    override fun toString(symbols: Symbols?): String =
        format("Shift right unsigned")

    internal object Codec : SelfInstructionCodec<UshrShiftBitwiseOperationInstruction>(
        UshrShiftBitwiseOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Comparison
///////////////////////////////////////////////////////////////////////////

public sealed class ComparisonOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes whether they are equal.
 * Null is accepted on either side.
 */
public data object EqComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Eq

    override fun toString(symbols: Symbols?): String =
        format("Check equality")

    internal object Codec :
        SelfInstructionCodec<EqComparisonOperationInstruction>(EqComparisonOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes whether they differ.
 * Null is accepted on either side.
 */
public data object NeqComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Neq

    override fun toString(symbols: Symbols?): String =
        format("Check inequality")

    internal object Codec :
        SelfInstructionCodec<NeqComparisonOperationInstruction>(NeqComparisonOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is less.
 * Strings compare by UTF-16 code unit.
 */
public data object LtComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Lt

    override fun toString(symbols: Symbols?): String =
        format("Check less than")

    internal object Codec :
        SelfInstructionCodec<LtComparisonOperationInstruction>(LtComparisonOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is less or equal.
 * Strings compare by UTF-16 code unit.
 */
public data object LteComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Lte

    override fun toString(symbols: Symbols?): String =
        format("Check less than or equal")

    internal object Codec :
        SelfInstructionCodec<LteComparisonOperationInstruction>(LteComparisonOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is greater.
 * Strings compare by UTF-16 code unit.
 */
public data object GtComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Gt

    override fun toString(symbols: Symbols?): String =
        format("Check greater than")

    internal object Codec :
        SelfInstructionCodec<GtComparisonOperationInstruction>(GtComparisonOperationInstruction)
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is greater or equal.
 * Strings compare by UTF-16 code unit.
 */
public data object GteComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Gte

    override fun toString(symbols: Symbols?): String =
        format("Check greater than or equal")

    internal object Codec :
        SelfInstructionCodec<GteComparisonOperationInstruction>(GteComparisonOperationInstruction)
}

/**
 * Pops the value, the end and the start, and pushes whether the value is in that range.
 * The end is included.
 */
public data object ContainsComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = Contains

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is in the range")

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

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is in the range, end excluded")

    internal object Codec : SelfInstructionCodec<ContainsUntilComparisonOperationInstruction>(
        ContainsUntilComparisonOperationInstruction
    )
}

/**
 * Pops a value and pushes whether it is null.
 */
public data object IsNullComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = IsNull

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is null")

    internal object Codec : SelfInstructionCodec<IsNullComparisonOperationInstruction>(
        IsNullComparisonOperationInstruction
    )
}

/**
 * Pops a value and pushes whether it is not null.
 */
public data object IsNotNullComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = IsNotNull

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is not null")

    internal object Codec : SelfInstructionCodec<IsNotNullComparisonOperationInstruction>(
        IsNotNullComparisonOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Logical
///////////////////////////////////////////////////////////////////////////

public sealed class LogicalOperationInstruction : OperationInstruction()

/**
 * Pops two Booleans and pushes whether both are true.
 */
public data object AndLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalAnd

    override fun toString(symbols: Symbols?): String =
        format("Logical and")

    internal object Codec :
        SelfInstructionCodec<AndLogicalOperationInstruction>(AndLogicalOperationInstruction)
}

/**
 * Pops two Booleans and pushes whether one of them is true.
 */
public data object OrLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalOr

    override fun toString(symbols: Symbols?): String =
        format("Logical or")

    internal object Codec :
        SelfInstructionCodec<OrLogicalOperationInstruction>(OrLogicalOperationInstruction)
}

/**
 * Pops a Boolean and pushes its negation.
 */
public data object NotLogicalOperationInstruction : LogicalOperationInstruction() {

    override val instructionId: InstructionId
        get() = LogicalNot

    override fun toString(symbols: Symbols?): String =
        format("Logical not")

    internal object Codec :
        SelfInstructionCodec<NotLogicalOperationInstruction>(NotLogicalOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Progression
///////////////////////////////////////////////////////////////////////////

/**
 * Pops the step, the end and the start, and pushes whether the progression is empty, then its last
 * element. The end is included and the step must be positive.
 */
public data object ProgressionOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Progression

    override fun toString(symbols: Symbols?): String =
        format("Create a progression")

    internal object Codec :
        SelfInstructionCodec<ProgressionOperationInstruction>(ProgressionOperationInstruction)
}

/**
 * Same as [ProgressionOperationInstruction] with an exclusive end.
 */
public data object ProgressionUntilOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionUntil

    override fun toString(symbols: Symbols?): String =
        format("Create a progression, end excluded")

    internal object Codec : SelfInstructionCodec<ProgressionUntilOperationInstruction>(
        ProgressionUntilOperationInstruction
    )
}

/**
 * Same as [ProgressionOperationInstruction] for a decreasing progression.
 */
public data object ProgressionDownToOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionDownTo

    override fun toString(symbols: Symbols?): String =
        format("Create a decreasing progression")

    internal object Codec : SelfInstructionCodec<ProgressionDownToOperationInstruction>(
        ProgressionDownToOperationInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Size
///////////////////////////////////////////////////////////////////////////

/**
 * Pops a String or ByteArray and pushes its size. A String size is in UTF-16 code units.
 */
public data object SizeOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Size

    override fun toString(symbols: Symbols?): String =
        format("Get the size")

    internal object Codec :
        SelfInstructionCodec<SizeOperationInstruction>(SizeOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Get
///////////////////////////////////////////////////////////////////////////

/**
 * Pops an Int index, then a String or ByteArray, and pushes the Char or Byte at it.
 * Out of range throws IndexOutOfBoundsException, like Kotlin get.
 */
public data object GetOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = Get

    override fun toString(symbols: Symbols?): String =
        format("Get the element at the index")

    internal object Codec :
        SelfInstructionCodec<GetOperationInstruction>(GetOperationInstruction)
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

/**
 * Pops the other String, then the receiver, and pushes whether the receiver contains it.
 */
public data class ContainsStringOperationInstruction(public val ignoreCase: Boolean) :
    OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringContains

    override fun toString(symbols: Symbols?): String {
        val case = ignoringCase(ignoreCase)
        val description = "Check whether the string contains the other$case"

        return format(description, "ignoreCase=$ignoreCase")
    }

    internal object Codec : InstructionCodec<ContainsStringOperationInstruction> {

        override fun BufferWriter.write(value: ContainsStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): ContainsStringOperationInstruction =
            ContainsStringOperationInstruction(readByte() != 0.toByte())
    }
}

/**
 * Pops the prefix, then the receiver, and pushes whether the receiver starts with it.
 */
public data class StartsWithStringOperationInstruction(public val ignoreCase: Boolean) :
    OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringStartsWith

    override fun toString(symbols: Symbols?): String {
        val case = ignoringCase(ignoreCase)
        val description = "Check whether the string starts with the prefix$case"

        return format(description, "ignoreCase=$ignoreCase")
    }

    internal object Codec : InstructionCodec<StartsWithStringOperationInstruction> {

        override fun BufferWriter.write(value: StartsWithStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): StartsWithStringOperationInstruction =
            StartsWithStringOperationInstruction(readByte() != 0.toByte())
    }
}

/**
 * Pops the suffix, then the receiver, and pushes whether the receiver ends with it.
 */
public data class EndsWithStringOperationInstruction(public val ignoreCase: Boolean) :
    OperationInstruction() {

    override val instructionId: InstructionId
        get() = StringEndsWith

    override fun toString(symbols: Symbols?): String {
        val case = ignoringCase(ignoreCase)
        val description = "Check whether the string ends with the suffix$case"

        return format(description, "ignoreCase=$ignoreCase")
    }

    internal object Codec : InstructionCodec<EndsWithStringOperationInstruction> {

        override fun BufferWriter.write(value: EndsWithStringOperationInstruction) {
            writeByte(if (value.ignoreCase) 1 else 0)
        }

        override fun BufferReader.read(): EndsWithStringOperationInstruction =
            EndsWithStringOperationInstruction(readByte() != 0.toByte())
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private fun ignoringCase(ignoreCase: Boolean): String = if (ignoreCase) ", ignoring case" else ""
