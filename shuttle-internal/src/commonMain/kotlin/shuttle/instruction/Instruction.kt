package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols
import shuttle.toByteChecking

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
    operands.forEach { operand -> append(' ').append(operand) }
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

@Suppress("UNCHECKED_CAST")
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.ordinal.toByteChecking()
    val codec = instruction.instructionId.codec as InstructionCodec<Instruction>

    writeByte(id)
    codec.write(instruction)
}

internal fun BufferReader.readInstruction(): Instruction {
    val id = InstructionId.entries.getOrElse(readByte().toInt()) { id ->
        throw IllegalStateException("Unknown instruction identifier: $id")
    }

    return id.codec.read()
}