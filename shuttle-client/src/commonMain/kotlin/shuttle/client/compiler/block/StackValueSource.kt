package shuttle.client.compiler.block

internal interface StackValueSource {

    fun push(block: Block)

    ///////////////////////////////////////////////////////////////////////////
    // Empty
    ///////////////////////////////////////////////////////////////////////////

    companion object Intrinsic: StackValueSource {

        override fun push(block: Block) = Unit
    }
}