package remex.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.coroutines.ContinuationInterceptor

internal actual val DefaultBlockingDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

// The outcome crosses as a value. Coroutines may copy a throwable that is thrown out of
// withContext, and the invocation knows the throwable of a lambda by its identity.
internal actual fun <T> runHolding(dispatcher: CoroutineDispatcher, block: () -> T): T {
    val outcome = runBlocking {
        val caller = loop()
        withContext(dispatcher) { runOn(caller) { runCatching(block) } }
    }

    return outcome.getOrThrow()
}

internal actual fun <T> Invocation.runEvent(block: () -> T): T = runBlocking {
    val caller = loop()
    event { runOn(caller, block) }
}

internal actual fun <T> blockOn(block: suspend () -> T): T = runBlocking { block() }

// The loop of a runBlocking, which the thread that called it runs while it waits.
private fun CoroutineScope.loop(): ContinuationInterceptor =
    checkNotNull(coroutineContext[ContinuationInterceptor])

// Sends the block to the thread that runs the loop, and waits for it on the calling thread. Called
// on the thread of a dispatcher, it keeps that dispatcher taken while the block runs elsewhere.
private fun <T> runOn(loop: ContinuationInterceptor, block: () -> T): T =
    runBlocking(loop) { block() }
