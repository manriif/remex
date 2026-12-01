package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions that compute values from operands.
 */
public sealed class OperationInstruction : Instruction()

/**
 * An operation on one operand, which it pops.
 */
public sealed interface UnaryOperationInstruction

/**
 * An operation on two operands, which pops the right one, then the left one.
 */
public sealed interface BinaryOperationInstruction

///////////////////////////////////////////////////////////////////////////
// Arithmetic
///////////////////////////////////////////////////////////////////////////

/**
 * The instructions that compute arithmetic, like Kotlin.
 */
public sealed class ArithmeticOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes their sum.
 */
public data object AddArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Add

    override fun toString(symbols: Symbols?): String =
        format("Add")
}

/**
 * Pops the right operand, then the left one, and pushes their difference.
 */
public data object SubArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Sub

    override fun toString(symbols: Symbols?): String =
        format("Subtract")
}

/**
 * Pops the right operand, then the left one, and pushes their product.
 */
public data object MulArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Mul

    override fun toString(symbols: Symbols?): String =
        format("Multiply")
}

/**
 * Pops the right operand, then the left one, and pushes their quotient.
 */
public data object DivArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Div

    override fun toString(symbols: Symbols?): String =
        format("Divide")
}

/**
 * Pops the right operand, then the left one, and pushes the remainder of their division.
 */
public data object RemArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Rem

    override fun toString(symbols: Symbols?): String =
        format("Compute the remainder")
}

/**
 * Pops a value and pushes its negation.
 */
public data object NegArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Neg

    override fun toString(symbols: Symbols?): String =
        format("Negate")
}

/**
 * Pops a value and pushes it plus one.
 */
public data object IncArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Inc

    override fun toString(symbols: Symbols?): String =
        format("Increment")
}

/**
 * Pops a value and pushes it minus one.
 */
public data object DecArithmeticOperationInstruction :
    ArithmeticOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Dec

    override fun toString(symbols: Symbols?): String =
        format("Decrement")
}

///////////////////////////////////////////////////////////////////////////
// Bitwise
///////////////////////////////////////////////////////////////////////////

/**
 * The instructions that combine the bits of integers.
 */
public sealed class BitwiseOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes their bitwise and.
 */
public data object AndBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = And

    override fun toString(symbols: Symbols?): String =
        format("Bitwise and")
}

/**
 * Pops the right operand, then the left one, and pushes their bitwise or.
 */
public data object OrBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Or

    override fun toString(symbols: Symbols?): String =
        format("Bitwise or")
}

/**
 * Pops the right operand, then the left one, and pushes their bitwise xor.
 */
public data object XorBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Xor

    override fun toString(symbols: Symbols?): String =
        format("Bitwise xor")
}

/**
 * Pops a value and pushes its bitwise inversion.
 */
public data object NotBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Not

    override fun toString(symbols: Symbols?): String =
        format("Bitwise inversion")
}

/**
 * Pops the bit count, then the value, and pushes the value shifted left, like Kotlin shl.
 */
public data object ShlShiftBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Shl

    override fun toString(symbols: Symbols?): String =
        format("Shift left")
}

/**
 * Pops the bit count, then the value, and pushes the value shifted right with its sign.
 * Like Kotlin shr.
 */
public data object ShrShiftBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Shr

    override fun toString(symbols: Symbols?): String =
        format("Shift right")
}

/**
 * Pops the bit count, then the value, and pushes the value shifted right with zeros.
 * Like Kotlin ushr.
 */
public data object UshrShiftBitwiseOperationInstruction :
    BitwiseOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Ushr

    override fun toString(symbols: Symbols?): String =
        format("Shift right unsigned")
}

///////////////////////////////////////////////////////////////////////////
// Comparison
///////////////////////////////////////////////////////////////////////////

/**
 * The instructions that compare two values.
 */
public sealed class ComparisonOperationInstruction : OperationInstruction()

/**
 * Pops the right operand, then the left one, and pushes whether they are equal.
 * Null is accepted on either side.
 */
public data object EqComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Eq

    override fun toString(symbols: Symbols?): String =
        format("Check equality")
}

/**
 * Pops the right operand, then the left one, and pushes whether they differ.
 * Null is accepted on either side.
 */
public data object NeqComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Neq

    override fun toString(symbols: Symbols?): String =
        format("Check inequality")
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is less.
 * Strings compare by UTF-16 code unit.
 */
public data object LtComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Lt

    override fun toString(symbols: Symbols?): String =
        format("Check less than")
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is less or equal.
 * Strings compare by UTF-16 code unit.
 */
public data object LteComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Lte

    override fun toString(symbols: Symbols?): String =
        format("Check less than or equal")
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is greater.
 * Strings compare by UTF-16 code unit.
 */
public data object GtComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Gt

    override fun toString(symbols: Symbols?): String =
        format("Check greater than")
}

/**
 * Pops the right operand, then the left one, and pushes whether the left one is greater or equal.
 * Strings compare by UTF-16 code unit.
 */
public data object GteComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Gte

    override fun toString(symbols: Symbols?): String =
        format("Check greater than or equal")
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
}

/**
 * Same as [ContainsComparisonOperationInstruction] with an exclusive end.
 */
public data object ContainsUntilComparisonOperationInstruction : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = ContainsUntil

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is in the range, end excluded")
}

/**
 * Pops the transfer leaves of two composites, the right one first, each with its first leaf on
 * top, and pushes the Int order of the left one to the right one, like Kotlin's compareTo. The
 * key is the one their service declared the composite under, from its type, its mapper and the
 * layout of its transfer.
 *
 * @property key the key that their service declared the composite under
 */
public class CompositeComparisonOperationInstruction(
    public val key: Long
) : ComparisonOperationInstruction() {

    override val instructionId: InstructionId
        get() = CompositeCompare

    override fun toString(symbols: Symbols?): String = format("Compare composites $key", key)

    internal companion object Codec : InstructionCodec<CompositeComparisonOperationInstruction> {

        override fun BufferWriter.write(value: CompositeComparisonOperationInstruction) {
            writeLong(value.key)
        }

        override fun BufferReader.read() = CompositeComparisonOperationInstruction(readLong())
    }
}

/**
 * Pops a value and pushes whether it is null.
 */
public data object IsNullComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = IsNull

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is null")
}

/**
 * Pops a value and pushes whether it is not null.
 */
public data object IsNotNullComparisonOperationInstruction :
    ComparisonOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = IsNotNull

    override fun toString(symbols: Symbols?): String =
        format("Check whether the value is not null")
}

///////////////////////////////////////////////////////////////////////////
// Logical
///////////////////////////////////////////////////////////////////////////

/**
 * The instructions that combine conditions.
 */
public sealed class LogicalOperationInstruction : OperationInstruction()

/**
 * Pops two Booleans and pushes whether both are true.
 */
public data object AndLogicalOperationInstruction :
    LogicalOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = LogicalAnd

    override fun toString(symbols: Symbols?): String =
        format("Logical and")
}

/**
 * Pops two Booleans and pushes whether one of them is true.
 */
public data object OrLogicalOperationInstruction :
    LogicalOperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = LogicalOr

    override fun toString(symbols: Symbols?): String =
        format("Logical or")
}

/**
 * Pops a Boolean and pushes its negation.
 */
public data object NotLogicalOperationInstruction :
    LogicalOperationInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = LogicalNot

    override fun toString(symbols: Symbols?): String =
        format("Logical not")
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
}

/**
 * Same as [ProgressionOperationInstruction] with an exclusive end.
 */
public data object ProgressionUntilOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionUntil

    override fun toString(symbols: Symbols?): String =
        format("Create a progression, end excluded")
}

/**
 * Same as [ProgressionOperationInstruction] for a decreasing progression.
 */
public data object ProgressionDownToOperationInstruction : OperationInstruction() {

    override val instructionId: InstructionId
        get() = ProgressionDownTo

    override fun toString(symbols: Symbols?): String =
        format("Create a decreasing progression")
}

///////////////////////////////////////////////////////////////////////////
// Size
///////////////////////////////////////////////////////////////////////////

/**
 * Pops a String, ByteArray or list and pushes its size. A String size is in UTF-16 code units.
 */
public data object SizeOperationInstruction : OperationInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Size

    override fun toString(symbols: Symbols?): String =
        format("Get the size")
}

///////////////////////////////////////////////////////////////////////////
// Get
///////////////////////////////////////////////////////////////////////////

/**
 * Pops an Int index, then a String, ByteArray or list, and pushes the Char, Byte or element at
 * it. Out of range throws IndexOutOfBoundsException, like Kotlin get.
 */
public data object GetOperationInstruction : OperationInstruction(), BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = Get

    override fun toString(symbols: Symbols?): String =
        format("Get the element at the index")
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

/**
 * Pops a value, then the receiver String, and pushes the receiver followed by the text of the
 * value, like Kotlin String.plus(Any?). Null gives "null".
 */
public data object ConcatStringOperationInstruction :
    OperationInstruction(),
    BinaryOperationInstruction {

    override val instructionId: InstructionId
        get() = StringConcat

    override fun toString(symbols: Symbols?): String =
        format("Concatenate the string and the text of the value")
}

/**
 * Pops the other String, then the receiver, and pushes whether the receiver contains it.
 */
public data class ContainsStringOperationInstruction(public val ignoreCase: Boolean) :
    OperationInstruction(),
    BinaryOperationInstruction {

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
    OperationInstruction(),
    BinaryOperationInstruction {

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
    OperationInstruction(),
    BinaryOperationInstruction {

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
