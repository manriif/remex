package shuttle.server.resource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Numbers the resources of every session of a server, so no id is ever given twice.
// A handle of another connection of the server then matches nothing, whatever its session id.
internal class ResourceCounter {

    private val mutex = Mutex()
    private var next = 0L

    suspend fun next(): Long = mutex.withLock { next++ }
}
