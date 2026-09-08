package shuttle.client.compiler.exception

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.instructions.CatchInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal class TryImpl(
    private val parentBlock: Block,
    body: BlockScope.() -> Unit
) : Try,
    UnsafeCloseableScope() {

    private val tryMarker = BlockMarker("try")
    private val catchEnd
    private val finally = BlockMarker("finally")
    private val catches = mutableListOf<BlockMarker>()

    private var isFinallyCalled = false

    init {
        parentBlock.run {
            addInstruction(CatchInstructionResolver.)

            blocked(tryMarker) {
                body()
            }
        }
    }

    override fun Catch(
        catchable: Catchable,
        body: (BlockScope.(exception: Caught) -> Unit)
    ): Try = notClosed {
        check(!isFinallyCalled) {
            "Catch block cannot be set after finally block"
        }


        this
    }

    override fun Finally(body: (BlockScope.() -> Unit)): Unit = notClosed {
        check(!isFinallyCalled) {
            "Only one finally block is allowed per try"
        }

        body()
        isFinallyCalled = true
    }

    override fun onClose() {

    }
}