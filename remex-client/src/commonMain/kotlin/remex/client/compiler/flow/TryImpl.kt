/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.flow

import remex.client.compiler.Label
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExitHandler
import remex.client.compiler.reference.FaultReferenceImpl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.flow.Try
import remex.client.dsl.reference.FaultReference
import remex.client.fault.Catchable
import remex.client.fault.CatchableImpl.Companion.impl
import remex.internal.instruction.CatchEnterExceptionInstruction
import remex.internal.instruction.CatchLeaveExceptionInstruction
import remex.internal.instruction.CheckExceptionInstruction
import remex.internal.instruction.IfTrueJumpInstruction
import remex.internal.instruction.ThrowExceptionInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.internal.value.ValueType
import remex.utils.closeable.UnsafeCloseableScope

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
            catches.forEach { [label, catchable] ->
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
        completions.forEach { [label, value] ->
            label.place()
            handle?.invoke(block, value)
            leave()
            block.addInstruction { ToJumpInstruction(endLabel.index) }
        }

        exits.forEach { [label, next] ->
            label.place()
            leave()
            next(block)
        }

        endLabel.place()
    }

    override fun <U> Catch(
        catchable: Catchable<*, U>,
        body: @BlockDsl (BlockScope<R>.(throwable: FaultReference<U>) -> T)
    ): Try<R, T> = scope.notClosed({ closedMessage("Try") }) {
        check(finallyBody == null) {
            "The Try takes no Catch after its Finally"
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
    fun finally(
        body: (Block<R>) -> Unit
    ): Expression<T> = scope.notClosed({ closedMessage("Try") }) {
        check(finallyBody == null) {
            "The Try takes one Finally"
        }

        finallyBody = body
        this
    }

    override val values: List<T>
        get() = completions.map { [_, value] -> value }

    // The value writes the whole Try, so a later Catch or Finally would be lost.
    override fun handleBranches(handle: (Block<R>, T) -> Unit) {
        scope.notClosed({ closedMessage("Try") }) {
            finalizeFlow(handle)
            scope.close()
        }
    }
}
