package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockIgnoreException
import shuttle.client.compiler.block.BlockScope
import shuttle.closeable.UnsafeCloseableScope

internal abstract class LoopControlFlow(protected val block: Block) : UnsafeCloseableScope() {

    private val bodyMarker = block.marker("loop_body")
    protected val breakMarker = block.marker("loop_break")

    init {
        block.addOnCloseListener(::close)
    }

    protected fun init(
        body: Loop.() -> Unit,
        onContinue: Block.() -> Unit
    ) {
        bodyMarker.mark()

        block.scoped {
            val impl = LoopImpl(this)

            // TODO: this won't work and the exception must be caught by the innermost scope
            try {
                body(impl)
            } catch (_: BreakException) {
                onContinue()
            } catch (_: ContinueException) {

            } finally {
                impl.close()
            }
        }
    }

    override fun onClose() {
        breakMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Exceptions
    ///////////////////////////////////////////////////////////////////////////

    private class BreakException : BlockIgnoreException()

    private class ContinueException : BlockIgnoreException()

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private class LoopImpl(scope: BlockScope) :
        Loop,
        BlockScope by scope,
        UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw BreakException()
        }

        override fun Continue(): Nothing = notClosed {
            throw ContinueException()
        }
    }
}