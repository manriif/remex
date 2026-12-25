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
@file:Suppress("UNUSED_PARAMETER")

package remex.utils.concurrent

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

/**
 * Runs coroutines on the event loop, many in a row. Dispatchers.Default yields to the loop every
 * 16 of them with setTimeout, which waits a millisecond on Node and up to four in a browser. This
 * one starts in a microtask and yields with setImmediate on Node, or a message elsewhere, which no
 * timer delays.
 */
internal object EventLoopDispatcher : CoroutineDispatcher() {

    private val queue = ArrayDeque<Runnable>()
    private var scheduled = false

    private val process: () -> Unit = ::process
    private val yielding = yielding(process)

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        queue.addLast(block)

        if (!scheduled) {
            scheduled = true
            queueMicrotask(process)
        }
    }

    // A single thread is as serial as it gets.
    override fun limitedParallelism(parallelism: Int, name: String?): CoroutineDispatcher = this

    private fun process() {
        repeat(TASKS_PER_TURN) {
            val task = queue.removeFirstOrNull()

            if (task == null) {
                scheduled = false
                return
            }

            task.run()
        }

        call(yielding)
    }
}

///////////////////////////////////////////////////////////////////////////
// Event loop
///////////////////////////////////////////////////////////////////////////

private fun queueMicrotask(callback: () -> Unit): Unit = js("queueMicrotask(callback)")

// A function running the callback at a next turn of the loop. The port of the channel does not
// keep a Node process alive.
private fun yielding(callback: () -> Unit): JsAny = js(
    """(typeof setImmediate === 'function')
        ? function () { setImmediate(callback); }
        : (function () {
            var channel = new MessageChannel();
            channel.port1.onmessage = function () { callback(); };
            if (typeof channel.port1.unref === 'function') channel.port1.unref();
            return function () { channel.port2.postMessage(null); };
        })()"""
)

private fun call(turn: JsAny): Unit = js("turn()")

private const val TASKS_PER_TURN = 1024
