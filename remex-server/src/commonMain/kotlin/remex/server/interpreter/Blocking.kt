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
import kotlinx.coroutines.withContext
import remex.server.function.BlockingCall

/**
 * The dispatcher blocking functions run on, unless the server is given another. A platform
 * without threads runs them in place.
 */
internal expect val DefaultBlockingDispatcher: CoroutineDispatcher

/**
 * Runs the block on the calling thread while that thread holds the dispatcher: the thread of the
 * dispatcher waits until the block ends, so nothing else runs on it meanwhile. A platform without
 * threads runs the block in place, its only thread being the one of the dispatcher.
 */
internal expect fun <T> runHolding(dispatcher: CoroutineDispatcher, block: () -> T): T

/**
 * Runs the block on the dispatcher, its thread interrupted when the caller is cancelled, where
 * threads can be interrupted.
 */
internal expect suspend fun <T> runInterruptibleOn(
    dispatcher: CoroutineDispatcher,
    block: () -> T
): T

/**
 * Runs a lambda its program no longer runs, which never suspends, as an event. It runs on the
 * calling thread, like a Kotlin lambda, while the thread of the program waits, or in place on a
 * platform without threads.
 */
internal expect fun <T> Invocation.runEvent(block: () -> T): T

/**
 * Waits on the calling thread until the block ends, for a caller that cannot suspend. A platform
 * without threads cannot wait, its only thread being the one the block needs.
 */
internal expect fun <T> blockOn(block: suspend () -> T): T

/**
 * The task whose blocking implementation the current thread runs, if any. A platform without
 * threads keeps it like the rest of the program.
 */
internal expect var BlockingTask: Task?

// Runs a blocking implementation of the task's call, the calling thread marked as running it.
private fun <T> Task.markedBlocking(block: () -> T): T {
    val previous = BlockingTask
    BlockingTask = this

    try {
        return block()
    } finally {
        BlockingTask = previous
    }
}

/**
 * The task whose blocking implementation the calling thread runs, when it belongs to the
 * invocation. The lambdas of the invocation that it calls then hold the program while they run,
 * kept ones included, called from the call of that task. A thread that runs the program
 * meanwhile, in the body of such a lambda, has none.
 */
internal val Invocation.blockingTask: Task?
    get() = BlockingTask?.takeIf { it.invocation === this && RunningInvocation !== this }

/**
 * Runs code of the program of the invocation, the calling thread marked as running it.
 */
internal inline fun <T> Invocation.markedRunning(block: () -> T): T {
    val previous = RunningInvocation
    RunningInvocation = this

    try {
        return block()
    } finally {
        RunningInvocation = previous
    }
}

/**
 * Runs the body of a lambda that the blocking implementation of the task calls. It runs on the
 * calling thread, like a Kotlin lambda, so a lock that this thread owns is still held in the body.
 * The program runs nothing else meanwhile. Until the body ends, the thread runs the program, so
 * what the body calls runs in place.
 */
internal fun <T> Task.holdingProgram(body: () -> T): T =
    runHolding(invocation.dispatcher) { invocation.markedRunning(body) }

/**
 * A call to a blocking function. Its implementation runs on the blocking dispatcher while the
 * program keeps running. The lambdas it calls meanwhile run on its thread, which holds the
 * program until they end.
 * In the body of a lambda that is not suspend, which must not suspend, it runs in place: the
 * caller of the lambda already waits for it, and nothing else of the program runs meanwhile.
 */
internal class BlockingCallImpl(private val task: Task) : BlockingCall {

    override suspend fun <T> run(interruptible: Boolean, implementation: () -> T): T {
        if (task.inPlace) {
            return implementation()
        }

        val dispatcher = task.invocation.blockingDispatcher

        if (interruptible) {
            return runInterruptibleOn(dispatcher) { task.markedBlocking(implementation) }
        }

        return withContext(dispatcher) { task.markedBlocking(implementation) }
    }
}
