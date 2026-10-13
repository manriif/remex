package shuttle.client.compiler.block

internal interface Operand {

    fun emit(block: Block<*>)

    ///////////////////////////////////////////////////////////////////////////
    // Implicit
    ///////////////////////////////////////////////////////////////////////////

    companion object Implicit : Operand {

        override fun emit(block: Block<*>) = Unit
    }
}