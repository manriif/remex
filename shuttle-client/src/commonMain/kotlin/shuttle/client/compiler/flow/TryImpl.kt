package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.ThrowBlockInterruption
import shuttle.client.compiler.instruction.ExceptionPendingInstruction
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.compiler.instruction.StackPendingInstruction
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.flow.Catchable
import shuttle.client.dsl.flow.Caught
import shuttle.client.dsl.flow.Try
import shuttle.closeable.UnsafeCloseableScope

internal class TryImpl<R, T>(
    private val block: Block<R>,
    body: BlockScope<R>.() -> T
) : Try<R, T>() {

    private val scope = UnsafeCloseableScope()

    private val catches = mutableListOf<Catch<T>>()
    private val endMarker = block.marker("try_end")
    private val finallyMarker = block.marker("try_finally")
    private val handleMarker = block.marker("try_handle")
    private val mainReturnMarker = block.marker("try_return")
    private val mainBodyResult: Result<T>

    init {
        block.run {
            addOnCloseListener {
                scope.close()

                if (!endMarker.isPlaced) {
                    finalizeFlow(null)
                }
            }

            addInstruction(ExceptionPendingInstruction.CatchEnter(finallyMarker))
            mainBodyResult = block.scoped(body)
        }
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?)  {
        check(!endMarker.isPlaced) {
            "Try has been finalized"
        }

        if (!finallyMarker.isPlaced) {
            finallyMarker.place()
        }

        block.addInstruction(ExceptionPendingInstruction.CatchLeave(handleMarker))
        handleMarker.place()

        // The interpreter adds the exception + a boolean indicating whether the exception is null
        // into the stack
        block.addInstruction(JumpPendingInstruction.IfNull(mainReturnMarker))

        // Check each catchable and jump to the body of the first one that match
        catches.forEach { (bodyMarker, _, _, catchable) ->
            block.addInstruction(ExceptionPendingInstruction.Check(catchable))
            block.addInstruction(JumpPendingInstruction.IfTrue(bodyMarker))
        }

        // Will only get executed if no catch handler has matched in which case no jumping to the
        // endMarker is performed
        block.addInstruction(ExceptionPendingInstruction.Throw)

        // Push catches result if requested and jump to the endMarker
        catches.forEach { (_, returnMarker, bodyResult, _) ->
            returnMarker.place()

            bodyResult.onSuccess { value ->
                handle?.invoke(block, value)
            }

            block.addInstruction(JumpPendingInstruction.To(endMarker))
        }

        mainReturnMarker.place()

        // Push the value from the main branch if requested
        mainBodyResult.onSuccess { value ->
            handle?.invoke(block, value)
        }

        endMarker.place()

        // Drop the exception from the stack
        block.addInstruction(StackPendingInstruction.Drop)
    }

    override fun Catch(
        catchable: Catchable,
        body: (BlockScope<R>.(caught: Caught) -> T)
    ): Try<R, T> = scope.notClosed {
        check(!finallyMarker.isPlaced) {
            "Catch block cannot be set after finally block"
        }

        val catchId = catches.size
        val bodyMarker = block.marker("try_catch_body_${catchId}", true)
        val returnMarker = block.marker("try_catch_return_${catchId}", true)

        val bodyResult = block.scoped<T> {
            CaughtImpl().use { caught ->
                body(this, caught)
            }
        }

        val catch = Catch(
            bodyMarker = bodyMarker,
            returnMarker = returnMarker,
            bodyResult = bodyResult,
            catchable = catchable
        )

        catches.add(catch)
        block.addInstruction(JumpPendingInstruction.To(returnMarker))

        this
    }

    override fun Finally(body: (BlockScope<R>.() -> Unit)): Expression<T> = scope.notClosed {
        check(!finallyMarker.isPlaced) {
            "Only one finally block is allowed per try"
        }

        finallyMarker.place()
        block.scoped(body)

        this
    }

    override fun handleBranches(handle: (Block<R>, T) -> Unit) =
        scope.notClosed { finalizeFlow(handle) }

    ///////////////////////////////////////////////////////////////////////////
    // Catch
    ///////////////////////////////////////////////////////////////////////////

    private data class Catch<T>(
        val bodyMarker: Label,
        val returnMarker: Label,
        val bodyResult: Result<T>,
        val catchable: Catchable
    )

    @Suppress("CanSealedSubClassBeObject")
    private class CaughtImpl : Caught, UnsafeCloseableScope() {

        override fun Rethrow(): Nothing = throw ThrowBlockInterruption()
    }
}