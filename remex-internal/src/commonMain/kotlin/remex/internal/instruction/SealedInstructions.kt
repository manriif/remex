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

/**
 * The instructions of sealed values. A sealed value is a handle holding its case and the fields
 * of that case. Cases are numbered depth-first through the hierarchy, so the cases below a sealed
 * class form a range.
 */
public sealed class SealedInstruction : Instruction()

/**
 * Pops the fields of the case, the first one on top, and pushes a sealed value of the case.
 *
 * @property case the index of the case
 * @property fields the number of fields of the case
 */
public class CreateSealedInstruction(
    public val case: Short,
    public val fields: Short
) : SealedInstruction() {

    override val instructionId: InstructionId
        get() = SealedCreate

    override fun toString(symbols: Symbols?): String =
        format("Create a sealed value of case $case from $fields fields", case, fields)

    internal companion object Codec : InstructionCodec<CreateSealedInstruction> {

        override fun BufferWriter.write(value: CreateSealedInstruction) {
            writeShort(value.case)
            writeShort(value.fields)
        }

        override fun BufferReader.read(): CreateSealedInstruction = CreateSealedInstruction(
            case = readShort(),
            fields = readShort()
        )
    }
}

/**
 * Pops a sealed value and pushes it when its case is between first and last. Otherwise it pushes
 * null, like Kotlin's as?, or when strict fails like as: with a NullPointerException for null,
 * with a ClassCastException for another case.
 *
 * @property first the first case that it accepts
 * @property last the last case that it accepts
 * @property strict whether `null` or another case fails instead of giving `null`
 */
public class CaseSealedInstruction(
    public val first: Short,
    public val last: Short,
    public val strict: Boolean
) : SealedInstruction() {

    override val instructionId: InstructionId
        get() = SealedCase

    override fun toString(symbols: Symbols?): String {
        val otherwise = if (strict) "fail" else "push null"
        val description = "Keep the sealed value if its case is between $first and $last, " +
                "else $otherwise"

        return format(description, first, last, strict)
    }

    internal companion object Codec : InstructionCodec<CaseSealedInstruction> {

        override fun BufferWriter.write(value: CaseSealedInstruction) {
            writeShort(value.first)
            writeShort(value.last)
            writeByte(if (value.strict) 1 else 0)
        }

        override fun BufferReader.read(): CaseSealedInstruction = CaseSealedInstruction(
            first = readShort(),
            last = readShort(),
            strict = readByte() != 0.toByte()
        )
    }
}

/**
 * Pops a sealed value and continues at the target of its case, the first target being that of
 * case first. A null value, or a case without target, continues at the default.
 *
 * @property first the case of the first target
 * @property targets the instruction index of each case from [first]
 * @property default the instruction index of `null`, or of a case without target
 */
public class SwitchSealedInstruction(
    public val first: Short,
    public val targets: List<Short>,
    public val default: Short
) : SealedInstruction() {

    override val instructionId: InstructionId
        get() = SealedSwitch

    override fun toString(symbols: Symbols?): String {
        val cases = targets.mapIndexed { index, target ->
            "${first + index} to ${symbols.labelName(target)}"
        }

        val description = "Jump by the case of the sealed value: ${cases.joinToString()}, " +
                "else to ${symbols.labelName(default)}"

        return format(description, first, targets, default)
    }

    internal companion object Codec : InstructionCodec<SwitchSealedInstruction> {

        override fun BufferWriter.write(value: SwitchSealedInstruction) {
            writeShort(value.first)
            writeShort(value.targets.size.toShort())
            value.targets.forEach(::writeShort)
            writeShort(value.default)
        }

        override fun BufferReader.read(): SwitchSealedInstruction {
            val first = readShort()
            val targets = List(readShort().toInt()) { readShort() }

            return SwitchSealedInstruction(first, targets, default = readShort())
        }
    }
}
