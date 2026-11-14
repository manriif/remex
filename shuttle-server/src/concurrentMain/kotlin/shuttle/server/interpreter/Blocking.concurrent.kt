package shuttle.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking

internal actual val DefaultBlockingDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

internal actual fun <T> runBlockingOn(dispatcher: CoroutineDispatcher, block: () -> T): T =
    runBlocking(dispatcher) { block() }

internal actual fun <T> Invocation.runEvent(block: () -> T): T = runBlocking { event { block() } }

internal actual fun <T> Invocation.markedBlocking(block: () -> T): T {
    val previous = BlockingInvocation
    BlockingInvocation = this

    try {
        return block()
    } finally {
        BlockingInvocation = previous
    }
}

internal actual val Invocation.onBlockingThread: Boolean
    get() = BlockingInvocation === this

// The invocation whose blocking implementation the current thread runs, if any.
internal expect var BlockingInvocation: Invocation?
