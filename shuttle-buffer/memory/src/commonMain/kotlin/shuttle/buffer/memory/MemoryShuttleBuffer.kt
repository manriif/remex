package shuttle.buffer.memory

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.buffer.ShuttleBuffer
import kotlin.coroutines.cancellation.CancellationException

/**
 * [ShuttleBuffer] that enqueue plain Kotlin object in the heap:
 *
 * - The [sink] pushes raw Kotlin objects to the [queue].
 * - The [source] pops raw Kotlin objects from the [queue].
 */
internal class MemoryShuttleBuffer : ShuttleBuffer {

    private val queue = ArrayDeque<MemoryElement<*>>()
    private val queueSize = MutableStateFlow(0)
    private val queueMutex = Mutex()

    override val source = MemoryShuttleSource(this)
    override val sink = MemoryShuttleSink(this)

    /**
     * Suspends until there is an element to read and returns that element's value ensuring it is of
     * the expected type [E].
     */
    suspend inline fun <V : Any, reified E : MemoryElement<V>> read(): V {
        val size = queueSize.first { it > 0 || it == BUFFER_CLOSED }

        if (size == BUFFER_CLOSED) {
            throw CancellationException("Buffer is closed")
        }

        val element = queueMutex.withLock { queue.removeFirst() }

        check(element is E) {
            "Expected to read an element of type ${E::class.simpleName} but actual type is " +
                    "${element::class.simpleName}"
        }

        return element.value
    }

    /**
     * Enqueue [element].
     */
    suspend inline fun write(element: MemoryElement<*>) = queueMutex.withLock {
        if (queueSize.value == -1) {
            throw CancellationException("Buffer is closed")
        }

        queue.addLast(element)
        queueSize.value = queue.size
    }

    override fun close() {
        if (queueSize.getAndUpdate { BUFFER_CLOSED } != BUFFER_CLOSED) {
            queue.clear()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        /**
         * Value indicating the buffer is closed.
         */
        private const val BUFFER_CLOSED = -1
    }
}