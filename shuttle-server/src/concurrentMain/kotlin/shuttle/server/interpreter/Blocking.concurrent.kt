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

internal actual fun <T> blockOn(block: suspend () -> T): T = runBlocking { block() }
