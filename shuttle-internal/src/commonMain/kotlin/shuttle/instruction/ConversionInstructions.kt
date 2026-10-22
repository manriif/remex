package shuttle.instruction

import shuttle.bytecode.Symbols

public sealed class ConversionInstruction : Instruction()

/**
 * Pops a value and pushes it converted to a Byte, like Kotlin toByte().
 */
public data object ByteConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToByte

    override fun toString(symbols: Symbols?): String =
        format("Convert to Byte")

    internal object Codec :
        SelfInstructionCodec<ByteConversionInstruction>(ByteConversionInstruction)
}

/**
 * Pops a value and pushes it converted to a Short, like Kotlin toShort().
 */
public data object ShortConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToShort

    override fun toString(symbols: Symbols?): String =
        format("Convert to Short")

    internal object Codec :
        SelfInstructionCodec<ShortConversionInstruction>(ShortConversionInstruction)
}

/**
 * Pops a value and pushes it converted to an Int, like Kotlin toInt().
 */
public data object IntConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToInt

    override fun toString(symbols: Symbols?): String =
        format("Convert to Int")

    internal object Codec :
        SelfInstructionCodec<IntConversionInstruction>(IntConversionInstruction)
}

/**
 * Pops a value and pushes it converted to a Long, like Kotlin toLong().
 */
public data object LongConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToLong

    override fun toString(symbols: Symbols?): String =
        format("Convert to Long")

    internal object Codec :
        SelfInstructionCodec<LongConversionInstruction>(LongConversionInstruction)
}

/**
 * Pops a value and pushes it converted to a Float, like Kotlin toFloat().
 */
public data object FloatConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToFloat

    override fun toString(symbols: Symbols?): String =
        format("Convert to Float")

    internal object Codec :
        SelfInstructionCodec<FloatConversionInstruction>(FloatConversionInstruction)
}

/**
 * Pops a value and pushes it converted to a Double, like Kotlin toDouble().
 */
public data object DoubleConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToDouble

    override fun toString(symbols: Symbols?): String =
        format("Convert to Double")

    internal object Codec :
        SelfInstructionCodec<DoubleConversionInstruction>(DoubleConversionInstruction)
}

/**
 * Pops a value and pushes it converted to a Char, like Kotlin toChar().
 */
public data object CharConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToChar

    override fun toString(symbols: Symbols?): String =
        format("Convert to Char")

    internal object Codec :
        SelfInstructionCodec<CharConversionInstruction>(CharConversionInstruction)
}

/**
 * Pops a value and pushes its string, like Kotlin toString(). Null gives "null".
 */
public data object StringConversionInstruction : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = ToString

    override fun toString(symbols: Symbols?): String =
        format("Convert to String")

    internal object Codec :
        SelfInstructionCodec<StringConversionInstruction>(StringConversionInstruction)
}
