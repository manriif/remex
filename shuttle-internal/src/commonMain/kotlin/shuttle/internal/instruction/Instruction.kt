package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

/**
 * The `id` is not encoded.
 */
public sealed class Instruction {

    internal abstract val instructionId: InstructionId

    /**
     * Returns a string representation of this instruction.
     */
    public abstract fun toString(symbols: Symbols?): String

    /**
     * Returns a string representation of this instruction.
     */
    final override fun toString(): String = toString(null)
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

// The mnemonic and the raw operands, then what the instruction does on a new line.
internal fun Instruction.format(description: String, vararg operands: Any): String = buildString {
    append(instructionId.name)
    operands.forEach { append(' ').append(it) }
    append('\n').append(description)
}

internal fun Symbols?.labelName(index: Short): String =
    this?.instruction(index.toInt())?.takeIf { it.isNotEmpty() }?.joinToString(" / ") { it.name }
        ?: "instruction $index"

internal fun Symbols?.constantName(index: Short): String =
    this?.constant(index.toInt())?.name ?: "C$index"

internal fun Symbols?.localName(index: Short): String =
    this?.local(index.toInt())?.name ?: "L$index"

///////////////////////////////////////////////////////////////////////////
// Codecs
///////////////////////////////////////////////////////////////////////////

// An instruction id is an unsigned byte, so there may be up to 256 instructions.
@Suppress("UNCHECKED_CAST")
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.ordinal
    val codec = instruction.instructionId.codec as InstructionCodec<Instruction>

    check(id <= UByte.MAX_VALUE.toInt()) { "Reached the maximum number of instructions" }

    writeByte(id.toUByte().toByte())
    codec.write(instruction)
}

internal fun BufferReader.readInstruction(): Instruction {
    val id = InstructionId.entries.getOrElse(readByte().toUByte().toInt()) { id ->
        throw IllegalStateException("Unknown instruction identifier: $id")
    }

    return id.codec.read()
}