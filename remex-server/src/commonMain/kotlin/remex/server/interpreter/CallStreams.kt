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
package remex.server.interpreter

import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.withContext
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.utils.flow.uncheckedFlow
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext

/**
 * The streams a service function receives, as Kotlin flows and collectors.
 * They work only during the call, since the invocation state behind them ends with it.
 * The invocation state is touched on the invocation dispatcher, whatever context collects.
 * A failing stream throws the Kotlin throwable of its program throwable into the function.
 * A function rethrowing it fails with that program throwable, not with a new match.
 * A flow it opens is called from the call of the task, like a Kotlin flow from its collection.
 */
internal class CallStreams(private val invocation: Invocation, private val task: Task) {

    /**
     * How the client declares what crosses, for the readers of the call.
     */
    val tables: SessionTables
        get() = invocation.host.tables

    private var active = true
    private var failures = emptyList<RuntimeThrowable>()
    private var lastContext: UsedContext? = null

    fun end() {
        active = false
    }

    /**
     * The program throwable a stream failed with, when the function rethrows its throwable.
     */
    fun failure(throwable: Throwable): RuntimeThrowable? = failures.standingFor(throwable)

    fun <T> flow(handle: RuntimeValue, element: (elements: LeafReader) -> T): Flow<T> =
        flow(invocation.source(handle), element)

    /**
     * Like a program loop, the collection closes on every way out, after its end included. The
     * elements of a flow of the client come as they were sent, several at a time, and are read
     * here, straight into the values of the function.
     */
    fun <T> flow(source: FlowSource, element: (elements: LeafReader) -> T): Flow<T> =
        uncheckedFlow { collector ->
            val job = currentCoroutineContext()[Job]
            val straight = source is FlowSource.Client
            val collection = onInvocation { invocation.open(source, task, straight) }

            try {
                if (collection is FlowCollection.Client && collection.elements.kept) {
                    while (true) {
                        val kept = onInvocation { invocation.kept(collection) } ?: break

                        repeat(kept.count) {
                            job?.ensureActive()
                            collector.emit(element(kept.element()))
                        }
                    }
                } else {
                    while (true) {
                        // An element converted when read touches the invocation, so it is read
                        // there.
                        val next = onInvocation {
                            invocation.next(collection, task)?.also { element ->
                                val _ = element.leaves
                            }
                        } ?: break

                        val reader = ElementReader(next.leaves, next.parent, this@CallStreams)

                        job?.ensureActive()
                        collector.emit(element(reader))
                    }
                }
            } finally {
                withContext(NonCancellable) { onInvocation { invocation.close(collection, task) } }
            }
        }

    fun <T> collector(
        handle: RuntimeValue,
        element: (value: T, results: LeafWriter) -> Unit
    ): FlowCollector<T> = CallCollector(resolve<CollectorTarget>(handle), element)

    // The collector that a function emits to. An element whose collector has room leaves at
    // once: its emit suspends only to wait for room, or to reach the invocation dispatcher, so
    // such an element costs no suspended state. The invocation owns a resource that an element
    // holds, like one a function returns, so the leaves are made on its dispatcher.
    private inner class CallCollector<T>(
        private val target: CollectorTarget,
        private val element: (value: T, results: LeafWriter) -> Unit
    ) : FlowCollector<T> {

        // Writes the leaves of each element in turn, and how many the last one had, which the
        // next one most likely has too.
        private var writer: StackLeafWriter? = null
        private var count = 4

        // Each way that suspends is a function of its own, called last, so this one keeps no
        // state between its calls.
        override suspend fun emit(value: T) {
            if (!active || !onInvocationDispatcher(currentCoroutineContext())) {
                return emitFromElsewhere(value)
            }

            val leaves = leaves(value)

            if (invocation.tryEmit(target, leaves)) {
                return
            }

            return emitWaiting(leaves)
        }

        private suspend fun emitWaiting(leaves: List<RuntimeValue>) =
            onInvocation { invocation.emit(target, leaves) }

        private suspend fun emitFromElsewhere(value: T) =
            onInvocation { invocation.emit(target, leaves(value)) }

        private fun leaves(value: T): List<RuntimeValue> {
            val leaves = ArrayList<RuntimeValue>(count)

            val writer = writer?.also { it.stack = leaves }
                ?: StackLeafWriter(leaves, invocation).also { writer = it }

            element(value, writer)
            count = leaves.size

            return leaves
        }
    }

    private suspend inline fun <T> onInvocation(crossinline block: suspend () -> T): T {
        check(active) {
            "A stream of a service function was used after the function returned"
        }

        // The throwable is rebuilt and kept on the invocation dispatcher, then thrown here.
        // Thrown out of withContext, coroutines could recover it as a copy, which is not the
        // throwable kept. A function already on the invocation dispatcher runs the block in place.
        val failure = try {
            return if (onInvocationDispatcher(currentCoroutineContext())) {
                kept(block)
            } else {
                withContext(invocation.dispatcher) { kept(block) }
            }
        } catch (cause: ProgramException) {
            cause
        }

        throw failure.throwable.throwable
    }

    // A function uses its streams from the same coroutine element after element, so the
    // dispatcher of a context is looked up once. The two are kept as one object, since the
    // coroutines of a function may run on several threads.
    private fun onInvocationDispatcher(context: CoroutineContext): Boolean {
        val last = lastContext

        if (last != null && last.context === context) {
            return last.onInvocation
        }

        val onInvocation = context[ContinuationInterceptor] === invocation.dispatcher

        lastContext = UsedContext(context, onInvocation)
        return onInvocation
    }

    private class UsedContext(val context: CoroutineContext, val onInvocation: Boolean)

    private suspend inline fun <T> kept(block: suspend () -> T): T = try {
        block()
    } catch (cause: ProgramException) {
        failures += cause.throwable
        val _ = cause.throwable.throwable
        throw cause
    }
}
