package shuttle.client.compiler.controlflow.exception

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.ReturnException
import shuttle.client.compiler.controlflow.Expression
import shuttle.client.compiler.instruction.ExceptionInstructionResolver
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.StackInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal class TryImpl<T>(
    private val block: Block,
    body: BlockScope.() -> T
) : Try<T>() {

    private val scope = UnsafeCloseableScope()

    private val handleMarker = block.marker("try_handle")
    private val cleanMarker = block.marker("try_clean")
    private val catches = linkedMapOf<BlockMarker, CatchableImpl>()

    init {
        block.run {
            addOnCloseListener {
                scope.close()
                onClose()
            }

            addInstruction(ExceptionInstructionResolver.Catch(handleMarker))

            scoped {
                val result = body()
                TODO()
            }
        }
    }

    override fun Catch(
        catchable: Catchable,
        body: (BlockScope.(caught: Caught) -> T)
    ): Try<T> = scope.notClosed {
        check(!handleMarker.isMarked) {
            "Catch block cannot be set after finally block"
        }

        val marker = block.marker("try_catch_${catches.size}", true)

        block.scoped {
            CaughtImpl().use { caught ->
                val result = body(this, caught)
                TODO()
            }
        }

        block.addInstruction(JumpInstructionResolver.To(cleanMarker))

        catches[marker] = when (catchable) {
            is CatchableImpl -> catchable
        }

        this
    }

    override fun Finally(body: (BlockScope.() -> Unit)): Expression<T> = scope.notClosed {
        check(!handleMarker.isMarked) {
            "Only one finally block is allowed per try"
        }

        // Execute the finally block before handling the catch blocks
        handleMarker.mark()
        block.scoped(body)

        this
    }

    private fun onClose(): Unit = block.run {
        if (!handleMarker.isMarked) {
            handleMarker.mark()
        }

        // Check each catchable and jump to the first one that match
        catches.forEach { (marker, catchable) ->
            addInstruction(ExceptionInstructionResolver.Check(catchable))
            addInstruction(JumpInstructionResolver.IfTrue(marker))
        }

        // Will only get executed if no catch handler has matched in which case no jumping to
        // cleaner is performed
        addInstruction(ExceptionInstructionResolver.Throw)

        // Drop the exception result from the stack
        cleanMarker.mark()
        addInstruction(StackInstructionResolver.Drop)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Caught
    ///////////////////////////////////////////////////////////////////////////

    private class CaughtThrownException : ReturnException() {

        override fun intercept(block: Block) {
            block.addInstruction(ExceptionInstructionResolver.Throw)
        }
    }

    @Suppress("CanSealedSubClassBeObject")
    private class CaughtImpl : Caught, UnsafeCloseableScope() {

        override fun Throw(): Nothing = throw CaughtThrownException()
    }
}