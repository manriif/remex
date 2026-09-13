package shuttle.client.compiler.block

internal fun interface StackValue {

    fun push(block: Block)

    ///////////////////////////////////////////////////////////////////////////
    // Empty
    ///////////////////////////////////////////////////////////////////////////

    companion object Intrinsic: StackValue {

        override fun push(block: Block) = Unit
    }
}