package shuttle.client.compiler.conversion

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.ConversionInstructionResolver

internal class ConversionSource(
    private val source: StackValueSource,
    private val conversion: Conversion
) : StackValueSource {

    override fun push(block: Block<*>) {
        source.push(block)
        block.addInstruction(ConversionInstructionResolver(conversion))
    }
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun StackValueSource.Owner.convert(conversion: Conversion) =
    ConversionSource(source, conversion)