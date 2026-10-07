package shuttle.client.compiler.controlflow.exception

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.ReturnException
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.instruction.ExceptionInstructionResolver
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.StackInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal class TryImpl<T>(
    private val block: Block,
    body: BlockScope.() -> T
) : Try<T>() {

    private val scope = UnsafeCloseableScope()

    private val catches = mutableListOf<Catch<T>>()
    private val handleMarker = block.marker("try_handle")
    private val endMarker = block.marker("try_end")
    private val mainReturnMarker = block.marker("try_return")
    private val mainBodyResult: Result<T>

    init {
        block.run {
            addOnCloseListener {
                scope.close()

                if (!endMarker.isMarked) {
                    finalizeFlow(null)
                }
            }

            addInstruction(ExceptionInstructionResolver.Catch(handleMarker))
            mainBodyResult = block.scoped(body)
        }
    }

    private fun finalizeFlow(handle: ((Block, T) -> Unit)?)  {
        check(!endMarker.isMarked) {
            "Try has been finalized"
        }

        if (!handleMarker.isMarked) {
            handleMarker.mark()
        }

        // The interpreter adds the exception + a boolean indicating whether the exception is null
        // into the stack
        block.addInstruction(JumpInstructionResolver.IfNull(mainReturnMarker))

        // Check each catchable and jump to the body of the first one that match
        catches.forEach { (bodyMarker, _, _, catchable) ->
            block.addInstruction(ExceptionInstructionResolver.Check(catchable))
            block.addInstruction(JumpInstructionResolver.IfTrue(bodyMarker))
        }

        // Will only get executed if no catch handler has matched in which case no jumping to the
        // endMarker is performed
        block.addInstruction(ExceptionInstructionResolver.Throw)

        // Push catches result if requested and jump to the endMarker
        catches.forEach { (_, returnMarker, bodyResult, _) ->
            returnMarker.mark()

            bodyResult.onSuccess { value ->
                handle?.invoke(block, value)
            }

            block.addInstruction(JumpInstructionResolver.To(endMarker))
        }

        mainReturnMarker.mark()

        // Push the value from the main branch if requested
        mainBodyResult.onSuccess { value ->
            handle?.invoke(block, value)
        }

        endMarker.mark()

        // Drop the exception from the stack
        block.addInstruction(StackInstructionResolver.Drop)
    }

    override fun Catch(
        catchable: Catchable,
        body: (BlockScope.(caught: Caught) -> T)
    ): Try<T> = scope.notClosed {
        check(!handleMarker.isMarked) {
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
            catchable = when (catchable) {
                is CatchableImpl -> catchable
            }
        )

        catches.add(catch)
        block.addInstruction(JumpInstructionResolver.To(returnMarker))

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

    override fun handleBranches(handle: (Block, T) -> Unit) =
        scope.notClosed { finalizeFlow(handle) }

    ///////////////////////////////////////////////////////////////////////////
    // Catch
    ///////////////////////////////////////////////////////////////////////////

    private data class Catch<T>(
        val bodyMarker: BlockMarker,
        val returnMarker: BlockMarker,
        val bodyResult: Result<T>,
        val catchable: CatchableImpl
    )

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