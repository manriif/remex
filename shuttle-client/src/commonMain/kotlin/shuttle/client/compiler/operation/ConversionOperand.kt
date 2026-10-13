package shuttle.client.compiler.operation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand

internal class ConversionOperand(
    private val operand: Operand,
    private val conversion: Conversion
) : Operand {

    override fun emit(block: Block<*>) {
        operand.emit(block)
        block.addInstruction(conversion)
    }
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun HasOperand.convert(conversion: Conversion) =
    ConversionOperand(operand, conversion)