package shuttle.client.compiler.literal

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand

internal class StringLiteralOperand(private val value: String) : Operand {

    override fun emit(block: Block<*>) {
        block.variables.stringLiteral(value).emit(block)
    }
}