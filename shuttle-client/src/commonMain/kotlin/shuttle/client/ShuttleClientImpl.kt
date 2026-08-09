@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.execution.Execution
import shuttle.client.execution.Operation
import shuttle.client.function.Function
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl(
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    context: CoroutineContext,
    maxConcurrentSessions: Int
) : ShuttleClient {

    private val coroutineScope = CoroutineScope(context)

    private val ongoingOperations = Array<Operation?>(maxConcurrentSessions) { null }
    private val pendingOperations = ArrayDeque<Operation>()
    private val operationsMutex = Mutex()

    private val closed = AtomicBoolean(false)

    init {
        coroutineScope.launch { loop() }
    }

    private fun ensureNotClosed() {
        check(!closed.load()) {
            "Client is closed"
        }
    }

    override suspend fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> execute(
        function: Function<Input, InputRef, OutputRef, Output>,
        input: Input
    ): Execution<Output> {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Operations
    ///////////////////////////////////////////////////////////////////////////

    private suspend fun enqueue(operation: Operation) = operationsMutex.withLock {
        pendingOperations.addLast(operation)
    }

    private suspend fun dequeue(): Operation? = operationsMutex.withLock {
        pendingOperations.removeFirstOrNull()
    }

    private suspend fun loop() {

    }

    override fun close() {
        if (closed.compareAndSet(expectedValue = false, newValue = true)) {
            coroutineScope.cancel("Client is closed")
        }
    }
}