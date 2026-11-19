package shuttle.client.compiler.literal

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.internal.value.Value

// Loads the literal from the constant pool.
internal class LiteralOperand(private val value: Value<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.variables.literal(value).emit(block)
    }
}