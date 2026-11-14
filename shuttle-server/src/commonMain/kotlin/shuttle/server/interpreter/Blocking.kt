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

// Runs a lambda its program no longer runs, which never suspends, as an event: the calling thread
// waits for it, or a platform without threads runs it in place.
internal expect fun <T> Invocation.runEvent(block: () -> T): T

// Runs a blocking implementation of the invocation, the calling thread marked as running it.
internal expect fun <T> Invocation.markedBlocking(block: () -> T): T

// Whether the calling thread runs a blocking implementation of the invocation. The lambdas of the
// invocation it calls then run back on the program thread, kept ones included.
internal expect val Invocation.onBlockingThread: Boolean

// A call to a blocking function. Its implementation runs on the blocking dispatcher while the
// program keeps running. The lambdas it calls meanwhile run back on the program thread.
// In the body of a lambda that is not suspend, which must not suspend, it runs in place: the
// caller of the lambda already waits for it, and nothing else of the program runs meanwhile.
internal class BlockingCallImpl(private val invocation: Invocation) : BlockingCall {

    override suspend fun <T> run(implementation: () -> T): T {
        if (currentCoroutineContext()[InPlace] != null) {
            return implementation()
        }

        return withContext(invocation.blockingDispatcher) {
            invocation.markedBlocking(implementation)
        }
    }
}

// Marks the run of a lambda body that is not suspend, where blocking calls run in place.
internal object InPlace : CoroutineContext.Element, CoroutineContext.Key<InPlace> {

    override val key: CoroutineContext.Key<*>
        get() = this
}
