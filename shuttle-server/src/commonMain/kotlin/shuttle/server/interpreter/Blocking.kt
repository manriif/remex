package shuttle.server.interpreter

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import shuttle.server.function.BlockingCall

// The dispatcher blocking functions run on, unless the server is given another. A platform
// without threads runs them in place.
internal expect val DefaultBlockingDispatcher: CoroutineDispatcher

// Runs the block on the dispatcher, the calling thread waiting until it ends. A platform without
// threads runs it in place, the program thread being the only one.
internal expect fun <T> runBlockingOn(dispatcher: CoroutineDispatcher, block: () -> T): T

// Runs the block on the dispatcher, its thread interrupted when the caller is cancelled, where
// threads can be interrupted.
internal expect suspend fun <T> runInterruptibleOn(
    dispatcher: CoroutineDispatcher,
    block: () -> T
): T

// Runs a lambda its program no longer runs, which never suspends, as an event: the calling thread
// waits for it, or a platform without threads runs it in place.
internal expect fun <T> Invocation.runEvent(block: () -> T): T

// Waits on the calling thread until the block ends, for a caller that cannot suspend. A platform
// without threads cannot wait, its only thread being the one the block needs.
internal expect fun <T> blockOn(block: suspend () -> T): T

// The task whose blocking implementation the current thread runs, if any. A platform without
// threads keeps it like the rest of the program.
internal expect var BlockingTask: Task?

// Runs a blocking implementation of the task's call, the calling thread marked as running it.
internal fun <T> Task.markedBlocking(block: () -> T): T {
    val previous = BlockingTask
    BlockingTask = this

    try {
        return block()
    } finally {
        BlockingTask = previous
    }
}

// The task whose blocking implementation the calling thread runs, when it belongs to the
// invocation. The lambdas of the invocation it calls then run back on the program thread, kept
// ones included, called from the call of that task.
internal val Invocation.blockingTask: Task?
    get() = BlockingTask?.takeIf { it.invocation === this }

// A call to a blocking function. Its implementation runs on the blocking dispatcher while the
// program keeps running. The lambdas it calls meanwhile run back on the program thread.
// In the body of a lambda that is not suspend, which must not suspend, it runs in place: the
// caller of the lambda already waits for it, and nothing else of the program runs meanwhile.
internal class BlockingCallImpl(private val task: Task) : BlockingCall {

    override suspend fun <T> run(interruptible: Boolean, implementation: () -> T): T {
        if (currentCoroutineContext()[InPlace] != null) {
            return implementation()
        }

        val dispatcher = task.invocation.blockingDispatcher

        if (interruptible) {
            return runInterruptibleOn(dispatcher) { task.markedBlocking(implementation) }
        }

        return withContext(dispatcher) { task.markedBlocking(implementation) }
    }
}

// Marks the run of a lambda body that is not suspend, where blocking calls run in place.
internal object InPlace : CoroutineContext.Element, CoroutineContext.Key<InPlace> {

    override val key: CoroutineContext.Key<*>
        get() = this
}
