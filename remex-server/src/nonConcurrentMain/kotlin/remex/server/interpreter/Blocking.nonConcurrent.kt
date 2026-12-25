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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual val DefaultBlockingDispatcher: CoroutineDispatcher
    get() = Dispatchers.Unconfined

/**
 * The only thread runs the program and its blocking implementations alike.
 */
internal actual var BlockingTask: Task? = null

internal actual fun <T> runHolding(dispatcher: CoroutineDispatcher, block: () -> T): T =
    block()

internal actual fun <T> Invocation.runEvent(block: () -> T): T = eventInPlace(block)

internal actual fun <T> blockOn(block: suspend () -> T): T =
    error("A server without threads cannot wait for a callback that is not suspend")

/**
 * The only thread cannot be interrupted, so the call ends on its own.
 */
internal actual suspend fun <T> runInterruptibleOn(
    dispatcher: CoroutineDispatcher,
    block: () -> T
): T = withContext(dispatcher) { block() }
