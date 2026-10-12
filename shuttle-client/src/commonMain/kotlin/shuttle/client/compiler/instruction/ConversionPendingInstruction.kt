package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.operation.Conversion
import shuttle.instruction.ByteConversionInstruction
import shuttle.instruction.CharConversionInstruction
import shuttle.instruction.DoubleConversionInstruction
import shuttle.instruction.FloatConversionInstruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.LongConversionInstruction
import shuttle.instruction.ShortConversionInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class ConversionPendingInstruction(private val conversion: Conversion) :
    PendingInstruction {

    override fun BlockMarkerResolver.resolve() = when (conversion) {
        ToByte -> ByteConversionInstruction
        ToShort -> ShortConversionInstruction
        ToInt -> IntConversionInstruction
        ToLong -> LongConversionInstruction
        ToFloat -> FloatConversionInstruction
        ToDouble -> DoubleConversionInstruction
        ToChar -> CharConversionInstruction
    }
}
