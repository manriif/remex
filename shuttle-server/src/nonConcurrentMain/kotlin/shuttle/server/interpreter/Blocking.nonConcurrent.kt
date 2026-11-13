package shuttle.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val DefaultBlockingDispatcher: CoroutineDispatcher
    get() = Dispatchers.Unconfined

internal actual fun <T> runBlockingOn(dispatcher: CoroutineDispatcher, block: () -> T): T =
    block()

internal actual fun <T> Invocation.runEvent(block: () -> T): T = eventInPlace(block)
