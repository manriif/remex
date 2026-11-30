package remex.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlin.native.concurrent.ThreadLocal

@ThreadLocal
internal actual var BlockingTask: Task? = null

/**
 * A native thread cannot be interrupted, so the call ends on its own.
 */
internal actual suspend fun <T> runInterruptibleOn(
    dispatcher: CoroutineDispatcher,
    block: () -> T
): T = withContext(dispatcher) { block() }
