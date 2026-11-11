package shuttle.server.resource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.value.ResourceId
import kotlin.random.Random

// The resources a session keeps for its client: those its invocations exported.
// They live until the client closes them or the connection ends.
// Ids are unique in the server. The random session id tells apart the handles of a connection
// to a previous run of the server.
internal class SessionResources(private val counter: ResourceCounter) {

    val session = Random.nextLong()

    private val mutex = Mutex()
    private val resources = mutableMapOf<Long, ResourceKey>()
    private val ids = mutableMapOf<ResourceKey, Long>()

    // The id of a resource leaving its invocation. The session keeps it from now on.
    suspend fun keep(resource: AutoCloseable): ResourceId = mutex.withLock {
        val key = ResourceKey(resource)

        val id = ids.getOrPut(key) {
            val id = counter.next()
            resources[id] = key
            id
        }

        ResourceId(session, id)
    }

    // The id of a resource the session keeps already, which the client holds.
    suspend fun kept(resource: AutoCloseable): ResourceId? = mutex.withLock {
        ids[ResourceKey(resource)]?.let { ResourceId(session, it) }
    }

    // The resource a client handle stands for.
    suspend fun resolve(id: ResourceId): AutoCloseable {
        check(id.session == session) {
            "The resource belongs to another connection"
        }

        val key = mutex.withLock { resources[id.id] }

        return checkNotNull(key) {
            "The resource is closed or belongs to another connection"
        }.resource
    }

    // A resource a program closed, which the session no longer keeps.
    suspend fun forget(resource: AutoCloseable) {
        mutex.withLock {
            val id = ids.remove(ResourceKey(resource)) ?: return
            val _ = resources.remove(id)
        }
    }

    // A resource the client closed.
    suspend fun release(id: Long) {
        val key = mutex.withLock {
            val key = resources.remove(id) ?: return
            val _ = ids.remove(key)
            key
        }

        key.resource.closeQuietly()
    }

    // The resources of an ended invocation that the session does not keep.
    suspend fun closeUnkept(resources: Collection<AutoCloseable>) {
        val unkept = mutex.withLock {
            resources.filter { ResourceKey(it) !in ids }
        }

        unkept.forEach { it.closeQuietly() }
    }

    // Every resource, once the connection ends.
    suspend fun closeAll() {
        val all = mutex.withLock {
            val all = resources.values.map { it.resource }
            resources.clear()
            ids.clear()
            all
        }

        all.forEach { it.closeQuietly() }
    }
}
