package shuttle.server.resource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.internal.value.ResourceId
import kotlin.random.Random

// The resources a session keeps for its client: those its invocations exported.
// They live until the client closes them or the connection ends.
// Ids are unique in the server. The random session id tells apart the handles of a connection
// to a previous run of the server.
internal class SessionResources(
    private val counter: ResourceCounter,
    private val onCloseFailure: (resource: AutoCloseable, cause: Throwable) -> Unit
) {

    val session = Random.nextLong()

    private val mutex = Mutex()
    private val resources = mutableMapOf<Long, ResourceKey>()
    private val ids = mutableMapOf<ResourceKey, Long>()

    // The resources that refused to close, with their last failure, like a buffer a statement the
    // session keeps still references. Each close of the session tries them again.
    private val refused = mutableMapOf<ResourceKey, Throwable>()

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

        close(listOf(key.resource))
    }

    // The resources of an ended invocation that the session does not keep.
    suspend fun closeUnkept(resources: Collection<AutoCloseable>) {
        val unkept = mutex.withLock {
            resources.filter { ResourceKey(it) !in ids }
        }

        close(unkept)
    }

    // Every resource, once the connection ends. One still refusing is reported.
    suspend fun closeAll() {
        val all = mutex.withLock {
            val all = resources.values.map { it.resource }
            resources.clear()
            ids.clear()
            all
        }

        close(all)

        val failures = mutex.withLock {
            val failures = refused.toMap()
            refused.clear()
            failures
        }

        failures.forEach { (key, cause) -> onCloseFailure(key.resource, cause) }
    }

    // Closes the resources, given in creation order, the last one first, like nested use. A
    // statement then closes before the connection it runs on. Then tries again those that refused
    // before. One refusing is kept.
    private suspend fun close(resources: List<AutoCloseable>) {
        val earlier = mutex.withLock { refused.keys.map { it.resource } }

        (resources.asReversed() + earlier).distinctBy(::ResourceKey).forEach { resource ->
            val cause = runCatching { resource.close() }.exceptionOrNull()
            val key = ResourceKey(resource)

            mutex.withLock {
                if (cause == null) {
                    val _ = refused.remove(key)
                } else {
                    refused[key] = cause
                }
            }
        }
    }
}
