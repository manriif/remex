package remex.server.resource

import remex.internal.value.ResourceId
import remex.utils.concurrent.SpinLock
import kotlin.random.Random

/**
 * The resources a session keeps for its client: those its invocations exported.
 * They live until the client closes them or the connection ends.
 * Ids are unique in the server, and a session resolves only its own.
 */
internal class SessionResources(
    private val counter: ResourceCounter,
    private val onCloseFailure: ((resource: AutoCloseable, cause: Throwable) -> Unit)?
) {

    val session = Random.nextLong()

    private val lock = SpinLock()
    private val resources = mutableMapOf<Long, ResourceKey>()
    private val ids = mutableMapOf<ResourceKey, Long>()

    // The resources that refused to close, with their last failure, like a buffer a statement the
    // session keeps still references. Each close of the session tries them again.
    private val refused = mutableMapOf<ResourceKey, Throwable>()

    /**
     * The id of a resource leaving its invocation. The session keeps it from now on.
     */
    fun keep(resource: AutoCloseable): ResourceId = lock.withLock {
        val key = ResourceKey(resource)

        val id = ids.getOrPut(key) {
            val id = counter.next()
            resources[id] = key
            id
        }

        ResourceId(id)
    }

    /**
     * The id of a resource the session keeps already, which the client holds.
     */
    fun kept(resource: AutoCloseable): ResourceId? = lock.withLock {
        ids[ResourceKey(resource)]?.let(::ResourceId)
    }

    /**
     * The keys of the resources the client handles stand for, those the session keeps.
     */
    fun keys(ids: List<ResourceId>): Map<ResourceId, ResourceKey> {
        if (ids.isEmpty()) {
            return emptyMap()
        }

        return lock.withLock {
            buildMap {
                ids.forEach { id -> resources[id.id]?.let { put(id, it) } }
            }
        }
    }

    /**
     * A resource a program closed, which the session no longer keeps.
     */
    fun forget(resource: AutoCloseable) {
        lock.withLock {
            val id = ids.remove(ResourceKey(resource)) ?: return
            resources.remove(id)?.released = true
        }
    }

    /**
     * A resource the client closed.
     */
    fun release(id: Long) {
        val key = lock.withLock {
            val key = resources.remove(id) ?: return
            val _ = ids.remove(key)
            key.released = true
            key
        }

        close(listOf(key.resource))
    }

    /**
     * The resources of an ended invocation that the session does not keep.
     */
    fun closeUnkept(resources: Collection<AutoCloseable>) {
        val unkept = if (resources.isEmpty()) {
            emptyList()
        } else {
            lock.withLock { resources.filter { ResourceKey(it) !in ids } }
        }

        close(unkept)
    }

    /**
     * Every resource, once the connection ends. One still refusing is reported.
     */
    fun closeAll() {
        val all = lock.withLock {
            val all = resources.values.map { it.resource }
            resources.clear()
            ids.clear()
            all
        }

        close(all)

        val failures = lock.withLock {
            val failures = refused.toMap()
            refused.clear()
            failures
        }

        failures.forEach { (key, cause) -> onCloseFailure?.invoke(key.resource, cause) }
    }

    // Closes the resources, given in creation order, the last one first, like nested use. A
    // statement then closes before the connection it runs on. Then tries again those that refused
    // before. One refusing is kept.
    private fun close(resources: List<AutoCloseable>) {
        val earlier = lock.withLock {
            if (refused.isEmpty()) emptyList() else refused.keys.map { it.resource }
        }

        if (resources.isEmpty() && earlier.isEmpty()) {
            return
        }

        (resources.asReversed() + earlier).distinctBy(::ResourceKey).forEach { resource ->
            val cause = runCatching { resource.close() }.exceptionOrNull()
            val key = ResourceKey(resource)

            lock.withLock {
                if (cause == null) {
                    val _ = refused.remove(key)
                } else {
                    refused[key] = cause
                }
            }
        }
    }
}
