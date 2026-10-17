package shuttle.buffer.memory

import shuttle.buffer.ShuttleBuffer

/**
 * Returns a new [ShuttleBuffer] that enqueue plain Kotlin object in the heap:
 *
 * - The [ShuttleBuffer.sink] pushes raw Kotlin objects to the `object-buffer`.
 * - The [ShuttleBuffer.source] pops raw Kotlin objects from the `object-buffer`.
 */
public fun ShuttleBuffer.Companion.memory(): ShuttleBuffer = MemoryShuttleBuffer()