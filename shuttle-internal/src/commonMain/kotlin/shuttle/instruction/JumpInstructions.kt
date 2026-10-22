package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class JumpInstruction(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = JumpIfFalse

    internal abstract class Codec<I : JumpInstruction>(private val instantiate: (Short) -> I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.instructionIndex)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

/**
 * Continues at the instruction index.
 */
public class ToJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpTo

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(instructionIndex)}", instructionIndex)

    internal companion object Codec : JumpInstruction.Codec<ToJumpInstruction>(::ToJumpInstruction)
}

/**
 * Pops a Boolean and continues at the instruction index when it is false.
 */
public class IfFalseJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfFalse

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(instructionIndex)} if false", instructionIndex)

    internal companion object Codec :
        JumpInstruction.Codec<IfFalseJumpInstruction>(::IfFalseJumpInstruction)
}

/**
 * Pops a Boolean and continues at the instruction index when it is true.
 */
public class IfTrueJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfTrue

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(instructionIndex)} if true", instructionIndex)

    internal companion object Codec :
        JumpInstruction.Codec<IfTrueJumpInstruction>(::IfTrueJumpInstruction)
}

/**
 * Pops a value and continues at the instruction index when it is null.
 */
public class IfNullJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfNull

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(instructionIndex)} if null", instructionIndex)

    internal companion object Codec :
        JumpInstruction.Codec<IfNullJumpInstruction>(::IfNullJumpInstruction)
}

/**
 * Pops a value and continues at the instruction index when it is not null.
 */
public class IfNotNullJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfNotNull

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(instructionIndex)} if not null", instructionIndex)

    internal companion object Codec :
        JumpInstruction.Codec<IfNotNullJumpInstruction>(::IfNotNullJumpInstruction)
}