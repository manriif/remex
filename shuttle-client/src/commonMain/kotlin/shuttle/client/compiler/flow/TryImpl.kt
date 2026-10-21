package shuttle.client.compiler.flow

import shuttle.instruction.DupStackInstruction
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.ThrowBlockInterruption
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.flow.Catchable
import shuttle.client.dsl.flow.CatchableImpl.Companion.impl
import shuttle.client.dsl.flow.Caught
import shuttle.client.dsl.flow.Try
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.CatchLeaveExceptionInstruction
import shuttle.instruction.CheckExceptionInstruction
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ThrowExceptionInstruction
import shuttle.instruction.ToJumpInstruction

internal class TryImpl<R, T>(
    private val block: Block<R>,
    body: BlockScope<R>.() -> T
) : Try<R, T>() {

    private val scope = UnsafeCloseableScope()

    private val catches = mutableListOf<Catch<T>>()
    private val endLabel = block.label("try_end")
    private val finallyLabel = block.label("try_finally")
    private val handleLabel = block.label("try_handle")
    private val mainReturnLabel = block.label("try_return")
    private val mainBodyResult: Result<T>

    init {
        block.run {
            addOnCloseListener {
                scope.close()

                if (!endLabel.isPlaced) {
                    finalizeFlow(null)
                }
            }

            addInstruction { CatchEnterExceptionInstruction(finallyLabel.index) }
            mainBodyResult = block.scoped(body)

            // Skip the catch bodies that may follow
            addInstruction { ToJumpInstruction(mainReturnLabel.index) }
        }
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?) {
        check(!endLabel.isPlaced) {
            "Try has been finalized"
        }

        if (!finallyLabel.isPlaced) {
            finallyLabel.place()
        }

        block.addInstruction { CatchLeaveExceptionInstruction(handleLabel.index) }
        handleLabel.place()

        // CatchLeave pushes the caught exception, or null when nothing was thrown.
        // JumpIfNull pops its value, so the exception is duplicated first.
        // Check leaves it on the stack. It is dropped at the end label.
        block.addInstruction(DupStackInstruction)
        block.addInstruction { IfNullJumpInstruction(endLabel.index) }

        // Check each catchable and jump to the body of the first one that match
        catches.forEach { (bodyLabel, _, _, catchable) ->
            catchable.impl.run {
                block.addInstruction(CheckExceptionInstruction(namespace, identifier))
            }

            block.addInstruction { IfTrueJumpInstruction(bodyLabel.index) }
        }

        // Will only get executed if no catch handler has matched in which case no jumping to the
        // endLabel is performed
        block.addInstruction(ThrowExceptionInstruction)

        // Push catches result if requested and jump to the endLabel
        catches.forEach { (_, returnLabel, bodyResult, _) ->
            returnLabel.place()

            bodyResult.onSuccess { value ->
                handle?.invoke(block, value)
            }

            block.addInstruction { ToJumpInstruction(endLabel.index) }
        }

        mainReturnLabel.place()

        // Push the value from the main branch if requested.
        // This runs before CatchLeave, so an exception thrown by the value is still caught.
        mainBodyResult.onSuccess { value ->
            handle?.invoke(block, value)
        }

        block.addInstruction { ToJumpInstruction(finallyLabel.index) }
        endLabel.place()

        // Drop the exception from the stack
        block.addInstruction(DropStackInstruction)
    }

    override fun Catch(
        catchable: Catchable<*, *>,
        body: (BlockScope<R>.(caught: Caught) -> T)
    ): Try<R, T> = scope.notClosed {
        check(!finallyLabel.isPlaced) {
            "Catch block cannot be set after finally block"
        }

        val catchId = catches.size
        val bodyLabel = block.label("try_catch_body_${catchId}", true)
        val returnLabel = block.label("try_catch_return_${catchId}")

        val bodyResult = block.scoped<T> {
            CaughtImpl().use { caught ->
                body(this, caught)
            }
        }

        val catch = Catch(
            bodyLabel = bodyLabel,
            returnLabel = returnLabel,
            bodyResult = bodyResult,
            catchable = catchable
        )

        catches.add(catch)
        block.addInstruction { ToJumpInstruction(returnLabel.index) }

        this
    }

    override fun Finally(body: (BlockScope<R>.() -> Unit)): Expression<T> = scope.notClosed {
        check(!finallyLabel.isPlaced) {
            "Only one finally block is allowed per try"
        }

        finallyLabel.place()
        block.scoped(body)

        this
    }

    override fun handleBranches(handle: (Block<R>, T) -> Unit) =
        scope.notClosed { finalizeFlow(handle) }

    ///////////////////////////////////////////////////////////////////////////
    // Catch
    ///////////////////////////////////////////////////////////////////////////

    private data class Catch<T>(
        val bodyLabel: Label,
        val returnLabel: Label,
        val bodyResult: Result<T>,
        val catchable: Catchable<*, *>
    )

    // TODO: Rethrow throws the exception on top of the stack. From an inner catch body it rethrows
    //  the inner exception, and in a Launch or Async body the stack is empty. Storing the caught
    //  exception in a local would fix both, once the interpreter design is settled.
    @Suppress("CanSealedSubClassBeObject")
    private class CaughtImpl : Caught, UnsafeCloseableScope() {

        override fun Rethrow(): Nothing = notClosed {
            throw ThrowBlockInterruption()
        }
    }

    companion object {

        // TODO: Throwing a new fault needs an instruction that builds it from the leaves of its
        //  data. Postponed until the interpreter shows how exceptions are best handled.
        fun <T> raise(block: Block<*>, catchable: Catchable<*, T>, data: T): Nothing =
            TODO("Throw is not supported yet")
    }
}