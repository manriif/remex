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

internal actual fun <T> runBlockingOn(dispatcher: CoroutineDispatcher, block: () -> T): T =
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
