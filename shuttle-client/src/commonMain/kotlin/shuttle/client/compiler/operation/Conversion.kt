package shuttle.client.compiler.operation

import shuttle.client.compiler.block.HasInstruction
import shuttle.instruction.ByteConversionInstruction
import shuttle.instruction.CharConversionInstruction
import shuttle.instruction.DoubleConversionInstruction
import shuttle.instruction.FloatConversionInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.LongConversionInstruction
import shuttle.instruction.ShortConversionInstruction
import shuttle.instruction.StringConversionInstruction

internal enum class Conversion(override val instruction: Instruction) : HasInstruction {
    ToByte(ByteConversionInstruction),
    ToShort(ShortConversionInstruction),
    ToInt(IntConversionInstruction),
    ToLong(LongConversionInstruction),
    ToFloat(FloatConversionInstruction),
    ToDouble(DoubleConversionInstruction),
    ToChar(CharConversionInstruction),
    ToString(StringConversionInstruction)
}