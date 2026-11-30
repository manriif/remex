package remex.server.resource

import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.fetchAndIncrement

/**
 * Numbers the resources of every session of a server, so no id is ever given twice.
 * A handle of another connection of the server then matches nothing, whatever its session id.
 */
internal class ResourceCounter {

    private val next = AtomicLong(0L)

    fun next(): Long = next.fetchAndIncrement()
}
