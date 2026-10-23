package shuttle.client.compiler.block

internal fun interface Operand {

    fun emit(block: Block<*>)

    ///////////////////////////////////////////////////////////////////////////
    // Implicit
    ///////////////////////////////////////////////////////////////////////////

    companion object Implicit : Operand {

        override fun emit(block: Block<*>) = Unit
    }
}