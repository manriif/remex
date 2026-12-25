/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols
import remex.internal.codec.byCode

/**
 * The instructions that continue at another instruction.
 */
public sealed class JumpInstruction(public val index: Short) : Instruction() {

    internal abstract class Codec<I : JumpInstruction>(instantiate: (Short) -> I) :
        ShortOperandCodec<I>(JumpInstruction::index, instantiate)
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
 * Pops two values and continues at the instruction index when the first compares to the second as
 * stated, like the comparison instruction then a jump if true.
 *
 * @property comparison how the first value must compare to the second for the jump
 */
public class CompareJumpInstruction(
    public val comparison: Comparison,
    index: Short
) : JumpInstruction(index) {

    override val instructionId: InstructionId
        get() = JumpIfCompare

    override fun toString(symbols: Symbols?): String =
        format("Jump to ${symbols.labelName(index)} if $comparison", comparison, index)

    internal companion object Codec : InstructionCodec<CompareJumpInstruction> {

        override fun BufferWriter.write(value: CompareJumpInstruction) {
            writeByte(value.comparison.code.toByte())
            writeShort(value.index)
        }

        override fun BufferReader.read(): CompareJumpInstruction {
            val comparison = Comparison.of(readByte().toUByte())
            checkNotNull(comparison) { "Unknown comparison" }

            return CompareJumpInstruction(comparison, readShort())
        }
    }
}

/**
 * How a compare and jump instruction compares its values, like the comparison instructions. The
 * code of a comparison is its encoding, whatever its place, so a new comparison takes the next
 * free code, and a code never changes once released.
 *
 * @property code the byte that encodes the comparison, unique among them
 */
public enum class Comparison(public val code: UByte) {

    Equal(0u),
    NotEqual(1u),
    Less(2u),
    LessOrEqual(3u),
    Greater(4u),
    GreaterOrEqual(5u);

    internal companion object {

        private val byCode = entries.byCode { it.code }

        /**
         * Returns the comparison that [code] encodes, or `null` when none does.
         */
        fun of(code: UByte): Comparison? = byCode[code.toInt()]
    }
}

/**
 * Pops an Int and continues at its target, the first target being the one of the first value.
 * A value without target, or null, continues at the default index.
 *
 * @property first the value of the first target
 * @property targets the instruction index of each value from [first]
 * @property default the instruction index of a value without target, or of `null`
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
