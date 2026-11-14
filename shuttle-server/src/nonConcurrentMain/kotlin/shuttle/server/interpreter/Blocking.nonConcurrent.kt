package shuttle.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val DefaultBlockingDispatcher: CoroutineDispatcher
    get() = Dispatchers.Unconfined

internal actual fun <T> runBlockingOn(dispatcher: CoroutineDispatcher, block: () -> T): T =
    block()

internal actual fun <T> Invocation.runEvent(block: () -> T): T = eventInPlace(block)

// The only thread runs the program and its blocking implementations alike.
internal actual fun <T> Invocation.markedBlocking(block: () -> T): T = block()

internal actual val Invocation.onBlockingThread: Boolean
    get() = false
