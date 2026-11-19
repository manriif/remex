package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.ExitHandler
import shuttle.client.compiler.Label
import shuttle.client.compiler.reference.FaultReferenceImpl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.reference.FaultReference
import shuttle.client.fault.Catchable
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.internal.instruction.CatchEnterExceptionInstruction
import shuttle.internal.instruction.CatchLeaveExceptionInstruction
import shuttle.internal.instruction.CheckExceptionInstruction
import shuttle.internal.instruction.IfTrueJumpInstruction
import shuttle.internal.instruction.ThrowExceptionInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.value.ValueType
import shuttle.utils.closeable.UnsafeCloseableScope

internal class TryImpl<R, T>(
    private val block: Block<R>,
    body: (Block<R>) -> Result<T>
) : Try<R, T>() {

    private val scope = UnsafeCloseableScope()

    private val throwable =
        block.variables.createLocal("throwable", ValueType.OfThrowable, temporary = true)

    private val handlerLabel = block.label("try_handler")
    private val catchHandlerLabel = block.label("try_catch_handler")
    private val rethrowLabel = block.label("try_rethrow")
    private val endLabel = block.label("try_end")

    private val catches = mutableListOf<Pair<Label, Catchable<*, *>>>()
    private val completions = mutableListOf<Pair<Label, T>>()
    private val exits = mutableListOf<Pair<Label, (Block<*>) -> Unit>>()
    private var finallyBody: ((Block<R>) -> Unit)? = null

    private val exitHandler = ExitHandler { exitBlock, next ->
        val label = block.label("try_exit")
        exitBlock.addInstruction { ToJumpInstruction(label.index) }
        exits.add(label to next)
    }

    init {
        block.addOnCloseListener {
            scope.close()

            if (!endLabel.isPlaced) {
                finalizeFlow(null)
            }
        }

        block.addInstruction { CatchEnterExceptionInstruction(handlerLabel.index) }
        applyBody("try_body", body)
    }

    private fun applyBody(name: String, body: (Block<R>) -> Result<T>) {
        body(block.child(name, exitHandler)).onSuccess { value ->
            val label = block.label("${name}_completion")
            block.addInstruction { ToJumpInstruction(label.index) }
            completions.add(label to value)
        }
    }

    private fun runFinally() {
        finallyBody?.invoke(block.child("try_finally"))
    }

    private fun leave() {
        block.addInstruction(CatchLeaveExceptionInstruction)
        runFinally()
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?) {
        check(!endLabel.isPlaced) {
            "Try has been finalized"
        }

        // Placing the handler closes the bodies, so every exit is known after it.
        // The handler jumps to the first catch that matches, or rethrows.
        handlerLabel.place()
        throwable.store(block)

        if (catches.isNotEmpty()) {
            catches.forEach { (label, catchable) ->
                throwable.emit(block)

                catchable.impl.run {
                    block.addInstruction(CheckExceptionInstruction(namespace, identifier))
                }

                block.addInstruction { IfTrueJumpInstruction(label.index) }
            }

            block.addInstruction { ToJumpInstruction(rethrowLabel.index) }

            // An exception thrown by a catch body also runs the finally body.
            catchHandlerLabel.place()
            throwable.store(block)
        }

        rethrowLabel.place()
        runFinally()
        throwable.emit(block)
        block.addInstruction(ThrowExceptionInstruction)

        // The value is pushed before leaving, so an exception thrown by it is still caught.
        completions.forEach { (label, value) ->
            label.place()
            handle?.invoke(block, value)
            leave()
            block.addInstruction { ToJumpInstruction(endLabel.index) }
        }

        exits.forEach { (label, next) ->
            label.place()
            leave()
            next(block)
        }

        endLabel.place()
    }

    override fun <U> Catch(
        catchable: Catchable<*, U>,
        body: @BlockDsl (BlockScope<R>.(throwable: FaultReference<U>) -> T)
    ): Try<R, T> = scope.notClosed {
        check(finallyBody == null) {
            "Catch block cannot be set after finally block"
        }

        catches.add(block.label("try_catch", true) to catchable)
        block.addInstruction { CatchEnterExceptionInstruction(catchHandlerLabel.index) }

        applyBody("try_catch") { catchBlock ->
            catchBlock.scoped<T> { body(this, FaultReferenceImpl(throwable, catchable.impl)) }
        }

        this
    }

    override fun Finally(body: (BlockScope<R>.() -> Unit)): Expression<T> =
        finally { it.scoped(body) }

    @IgnorableReturnValue
    fun finally(body: (Block<R>) -> Unit): Expression<T> = scope.notClosed {
        check(finallyBody == null) {
            "Only one finally block is allowed per try"
        }

        finallyBody = body
        this
    }

    override fun handleBranches(handle: (Block<R>, T) -> Unit) =
        scope.notClosed { finalizeFlow(handle) }
}
