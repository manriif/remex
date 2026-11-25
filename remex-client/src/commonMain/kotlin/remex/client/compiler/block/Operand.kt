package remex.client.compiler.block

internal fun interface Operand {

    fun emit(block: Block<*>)
}