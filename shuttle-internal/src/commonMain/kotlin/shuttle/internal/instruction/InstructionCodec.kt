package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter

internal interface InstructionCodec<I : Instruction> {

    fun BufferWriter.write(value: I)

    fun BufferReader.read(): I
}

///////////////////////////////////////////////////////////////////////////
// Short operand
///////////////////////////////////////////////////////////////////////////

internal abstract class ShortOperandCodec<I : Instruction>(
    private val operand: (I) -> Short,
    private val instantiate: (Short) -> I
) : InstructionCodec<I> {

    override fun BufferWriter.write(value: I) {
        writeShort(operand(value))
    }

    override fun BufferReader.read(): I = instantiate(readShort())
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(writer: BufferWriter)
internal fun <T : Instruction> InstructionCodec<T>.write(value: T) {
    writer.write(value)
}

context(reader: BufferReader)
internal fun <T : Instruction> InstructionCodec<T>.read(): T = reader.read()