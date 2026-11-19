package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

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
/**
 * Pops an Int and continues at its target, the first target being the one of the first value.
 * A value without target, or null, continues at the default index.
 */
public class SwitchJumpInstruction(
    public val first: Int,
    public val targets: List<Short>,
    public val default: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = JumpSwitch

    override fun toString(symbols: Symbols?): String {
        val cases = targets.mapIndexed { index, target ->
            "${first + index} to ${symbols.labelName(target)}"
        }

        val description = "Jump by the value: ${cases.joinToString()}, " +
                "else to ${symbols.labelName(default)}"

        return format(description, first, targets, default)
    }

    internal companion object Codec : InstructionCodec<SwitchJumpInstruction> {

        override fun BufferWriter.write(value: SwitchJumpInstruction) {
            writeInt(value.first)
            writeShort(value.targets.size.toShort())
            value.targets.forEach(::writeShort)
            writeShort(value.default)
        }

        override fun BufferReader.read(): SwitchJumpInstruction {
            val first = readInt()
            val targets = List(readShort().toInt()) { readShort() }

            return SwitchJumpInstruction(first, targets, default = readShort())
        }
    }
}
