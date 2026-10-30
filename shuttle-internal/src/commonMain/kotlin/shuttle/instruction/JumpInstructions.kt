package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class JumpInstruction(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = JumpIfFalse

    internal abstract class Codec<I : JumpInstruction>(private val instantiate: (Short) -> I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

/**
 * Continues at the instruction index.
 */
public class ToJumpInstruction(index: Short) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpTo

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)}", index)

    internal companion object Codec : JumpInstruction.Codec<ToJumpInstruction>(::ToJumpInstruction)
}

/**
 * Pops a Boolean and continues at the instruction index when it is false.
 */
public class IfFalseJumpInstruction(index: Short) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpIfFalse

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)} if false", index)

    internal companion object Codec :
        JumpInstruction.Codec<IfFalseJumpInstruction>(::IfFalseJumpInstruction)
}

/**
 * Pops a Boolean and continues at the instruction index when it is true.
 */
public class IfTrueJumpInstruction(index: Short) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpIfTrue

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)} if true", index)

    internal companion object Codec :
        JumpInstruction.Codec<IfTrueJumpInstruction>(::IfTrueJumpInstruction)
}

/**
 * Pops a value and continues at the instruction index when it is null.
 */
public class IfNullJumpInstruction(index: Short) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpIfNull

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)} if null", index)

    internal companion object Codec :
        JumpInstruction.Codec<IfNullJumpInstruction>(::IfNullJumpInstruction)
}

/**
 * Pops a value and continues at the instruction index when it is not null.
 */
public class IfNotNullJumpInstruction(index: Short) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpIfNotNull

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)} if not null", index)

    internal companion object Codec :
        JumpInstruction.Codec<IfNotNullJumpInstruction>(::IfNotNullJumpInstruction)
}