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
package remex.utils.concurrent

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Elements that producers add without waiting and one consumer takes, waiting only when none is
 * left. A channel costs more at each element, which a stream of many small ones pays for. Once
 * closed, the consumer takes what is left, then the end.
 */
public class SingleConsumerQueue<T> {

    private val lock = SpinLock()
    private val elements = ArrayDeque<T>()
    private var waiter: CancellableContinuation<Unit>? = null
    private var closed = false

    /**
     * What the queue was closed with, read once the consumer reached its end.
     */
    public var failure: Throwable? = null
        private set

    /**
     * Adds [element] for the consumer.
     */
    public fun add(element: T) {
        check(offer(element)) { "The queue is closed" }
    }

    /**
     * Adds the element, unless the queue is closed.
     */
    public fun offer(element: T): Boolean {
        val waiter = lock.withLock {
            if (closed) {
                return false
            }

            elements.addLast(element)
            takeWaiter()
        }

        waiter?.resume(Unit)
        return true
    }

    /**
     * Adds every element of [batch] for the consumer, in order.
     */
    public fun addAll(batch: Collection<T>) {
        if (batch.isEmpty()) {
            return
        }

        lock.withLock {
            check(!closed) { "The queue is closed" }
            elements.addAll(batch)
            takeWaiter()
        }?.resume(Unit)
    }

    /**
     * Closing twice keeps the first failure.
     */
    public fun close(cause: Throwable? = null) {
        lock.withLock {
            if (closed) {
                return
            }

            closed = true
            failure = cause
            takeWaiter()
        }?.resume(Unit)
    }

    /**
     * The next element, null when there is none for now, without waiting.
     */
    public fun poll(): T? = lock.withLock { elements.removeFirstOrNull() }

    /**
     * The next element. A queue closed with a failure throws it once empty, a queue closed
     * without one returns null.
     */
    public suspend fun take(): T? {
        while (true) {
            lock.withLock {
                if (elements.isNotEmpty()) {
                    return elements.removeFirst()
                }

                if (closed) {
                    failure?.let { throw it }
                    return null
                }
            }

            await()
        }
    }

    /**
     * Moves every element added meanwhile into the batch, waiting for at least one. True once the
     * queue is closed and empty, its end.
     */
    public suspend fun drain(batch: MutableList<T>): Boolean {
        while (true) {
            lock.withLock {
                if (elements.isNotEmpty()) {
                    batch.addAll(elements)
                    elements.clear()
                    return false
                }

                if (closed) {
                    return true
                }
            }

            await()
        }
    }

    // Under the lock.
    private fun takeWaiter(): CancellableContinuation<Unit>? = waiter.also { waiter = null }

    // Until an element or the end comes. The consumer checks again once woken.
    @Suppress("RemoveExplicitTypeArguments")
    private suspend fun await() = suspendCancellableCoroutine<Unit> { continuation ->
        continuation.invokeOnCancellation {
            lock.withLock {
                if (waiter === continuation) {
                    waiter = null
                }
            }
        }

        val ready = lock.withLock {
            val ready = elements.isNotEmpty() || closed

            if (!ready) {
                waiter = continuation
            }

            ready
        }

        if (ready) {
            continuation.resume(Unit)
        }
    }
}
