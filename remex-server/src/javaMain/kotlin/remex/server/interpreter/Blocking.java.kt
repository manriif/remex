package remex.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runInterruptible

private val CurrentBlockingTask = ThreadLocal<Task?>()

internal actual var BlockingTask: Task?
    get() = CurrentBlockingTask.get()
    set(value) = CurrentBlockingTask.set(value)

/**
 * Like Kotlin's runInterruptible.
 */
internal actual suspend fun <T> runInterruptibleOn(
    dispatcher: CoroutineDispatcher,
    block: () -> T
): T = runInterruptible(dispatcher, block)