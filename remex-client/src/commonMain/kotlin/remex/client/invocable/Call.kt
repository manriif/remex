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
package remex.client.invocable

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import remex.client.invocable.CallState.Completed

/**
 * A program or a service function running on its own, which [Invocable.call] returns.
 *
 * It tells the [state] of the run and gives the [echoes] of the program. [cancel] stops it, and
 * [await] suspends until its output.
 *
 * ```kotlin
 * val call = purge.call("draft")
 *
 * call.echoes.collect { message -> println(message) }
 *
 * val deleted = call.await()
 * ```
 *
 * @param T the type of its output
 */
public sealed interface Call<T> {

    /**
     * The state of the call, from [CallState.Queued] to [CallState.Running], then a
     * [CallState.Completed] with its output or its failure.
     */
    public val state: StateFlow<CallState<T>>

    /**
     * The messages that the program writes with `Echo`, as they arrive.
     *
     * The flow completes when the call ends. A message waits for a collector, so collecting after
     * the call started misses none. Each message goes to a single collector.
     */
    public val echoes: Flow<String>

    /**
     * What names the call on the server, as the observer of the server sees it. Null until the
     * call reaches the server.
     */
    public val id: CallId?

    /**
     * Cancels the call, which stops its run on the server. Its state then becomes a
     * [CallState.Failed] with a `CancellationException`.
     */
    public fun cancel(cause: CancellationException? = null)
}

///////////////////////////////////////////////////////////////////////////
// Id
///////////////////////////////////////////////////////////////////////////

/**
 * The two numbers that name a [Call] on its server, which the observer of the server gets too.
 *
 * ```kotlin
 * call.id?.let { id -> println("session ${id.session}, invocation ${id.invocation}") }
 * ```
 *
 * @property session the number of the session that runs the call
 * @property invocation the number of the run of the call in its session
 */
public data class CallId(val session: Long, val invocation: Long)

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Suspends until the call completes, then returns its output or throws its failure.
 *
 * Cancelling the coroutine that waits stops the wait, not the call. [Call.cancel] stops the call.
 */
public suspend fun <T> Call<T>.await(): T {
    return when (val state = state.filterIsInstance<Completed<T>>().first()) {
        is Failed -> throw state.cause
        is Executed -> state.value
    }
}
