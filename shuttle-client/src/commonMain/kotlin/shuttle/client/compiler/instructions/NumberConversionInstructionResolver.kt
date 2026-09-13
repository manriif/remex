package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.numbers.NumberConversion
import shuttle.instruction.ByteConversionInstruction
import shuttle.instruction.DoubleConversionInstruction
import shuttle.instruction.FloatConversionInstruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.LongConversionInstruction
import shuttle.instruction.ShortConversionInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class NumberConversionInstructionResolver(private val conversion: NumberConversion) :
    InstructionResolver {

    override fun BlockMarkerResolver.resolve() = when (conversion) {
        NumberConversion.ToByte -> ByteConversionInstruction
        NumberConversion.ToShort -> ShortConversionInstruction
        NumberConversion.ToInt -> IntConversionInstruction
        NumberConversion.ToLong -> LongConversionInstruction
        NumberConversion.ToFloat -> FloatConversionInstruction
        NumberConversion.ToDouble -> DoubleConversionInstruction
    }
}
