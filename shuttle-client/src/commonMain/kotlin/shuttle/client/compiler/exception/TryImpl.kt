package shuttle.client.compiler.exception

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockIgnoreException
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.instructions.ExceptionInstructionResolver
import shuttle.client.compiler.instructions.JumpInstructionResolver
import shuttle.client.compiler.instructions.StackInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal class TryImpl(
    private val block: Block,
    body: BlockScope.() -> Unit
) : Try,
    UnsafeCloseableScope() {

    private val handler = block.marker("try_handler")
    private val cleaner = block.marker("try_cleaner")
    private val catches = linkedMapOf<BlockMarker, CatchableImpl>()

    init {
        block.run {
            addOnCloseListener(::close)
            addInstruction(ExceptionInstructionResolver.Catch(handler))
            scoped(body)
        }
    }

    override fun Catch(
        catchable: Catchable,
        body: (BlockScope.(caught: Caught) -> Unit)
    ): Try = notClosed {
        check(!handler.isMarked) {
            "Catch block cannot be set after finally block"
        }

        val marker = block.marker("try_catch_${catches.size}")
        marker.mark()

        val thrown = block.scoped {
            val caught = CaughtImpl()

            // TODO: this won't work and the exception must be caught by the innermost scope
            try {
                body(caught)
                false
            } catch (_: CaughtThrownException) {
                true
            } finally {
                caught.close()
            }
        }

        if (thrown) {
            block.addInstruction(ExceptionInstructionResolver.Throw)
        } else {
            block.addInstruction(JumpInstructionResolver.To(cleaner))
        }

        catches[marker] = when (catchable) {
            is CatchableImpl -> catchable
        }

        this
    }

    override fun Finally(body: (BlockScope.() -> Unit)): Unit = notClosed {
        check(!handler.isMarked) {
            "Only one finally block is allowed per try"
        }

        // Execute the finally block before handling the catch blocks
        handler.mark()
        block.scoped(body)
    }

    override fun onClose(): Unit = block.run {
        if (!handler.isMarked) {
            handler.mark()
        }

        // Check each catchable and jump to the first one that match
        // TODO: short path optimization
        catches.forEach { (marker, catchable) ->
            addInstruction(ExceptionInstructionResolver.Check(catchable))
            addInstruction(JumpInstructionResolver.IfTrue(marker))
        }

        // Will only get executed if no catch handler has matched in which case no jumping to
        // cleaner is performed
        addInstruction(ExceptionInstructionResolver.Throw)

        // Drop the exception result from the stack
        cleaner.mark()
        addInstruction(StackInstructionResolver.Drop)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Caught
    ///////////////////////////////////////////////////////////////////////////

    private class CaughtThrownException : BlockIgnoreException()

    private class CaughtImpl :
        Caught,
        UnsafeCloseableScope() {

        override fun Throw(): Nothing = throw CaughtThrownException()
    }
}