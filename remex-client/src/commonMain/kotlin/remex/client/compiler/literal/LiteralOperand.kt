package remex.client.compiler.literal

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.internal.value.Value

/**
 * Loads the literal from the constant pool.
 */
internal class LiteralOperand(val value: Value<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.variables.literal(value).emit(block)
    }
}