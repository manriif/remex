/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.resource

import remex.internal.value.ResourceId
import remex.utils.concurrent.SpinLock
import kotlin.random.Random

/**
 * The resources a session keeps for its client: those its invocations exported.
 * They live until the client closes them or the connection ends.
 * Ids are unique in the server, and a session resolves only its own.
 *
 * A close may suspend, so it comes in two steps. A function that does not suspend takes what is
 * to close out of the session, and [close] closes it. Most ends of an invocation take nothing,
 * and never suspend for it.
 */
internal class SessionResources(
    private val counter: ResourceCounter,
    private val onCloseFailure: ((resource: Any, cause: Throwable) -> Unit)?
) {

    val session = Random.nextLong()

    private val lock = SpinLock()
    private val resources = mutableMapOf<Long, ResourceKey>()
    private val ids = mutableMapOf<ResourceKey, Long>()

    // The resources that refused to close, with their last failure, like a buffer a statement the
    // session keeps still references. Each close of the session tries them again.
    private val refused = mutableMapOf<ResourceKey, Throwable>()

    // The reply that was the first to hand each resource to the client, and what each such reply
    // handed. A reply that its client never took gives them back, see returnedBy.
    private val origins = mutableMapOf<Long, Long>()
    private val returned = mutableMapOf<Long, MutableList<Long>>()

    /**
     * The id of a resource leaving its invocation. The session keeps it from now on.
     */
    fun keep(resource: Any): ResourceId = lock.withLock {
        val key = ResourceKey(resource)

        val id = ids.getOrPut(key) {
            val id = counter.next()
            resources[id] = key
            id
        }

        ResourceId(id)
    }

    /**
     * The id of a resource that a message hands to the client, kept from now on. The reply of an
     * invocation names itself as [reply], and the resources that it is the first to hand over
     * belong to it. One that another message hands over too may be held through that message,
     * so it no longer belongs to a reply.
     */
    fun grant(resource: Any, reply: Long? = null): ResourceId = lock.withLock {
        val key = ResourceKey(resource)
        val known = ids[key]

        if (known != null) {
            if (origins[known] != reply) {
                disown(known)
            }

            return@withLock ResourceId(known)
        }

        val id = counter.next()

        resources[id] = key
        ids[key] = id

        if (reply != null) {
            origins[id] = reply
            returned.getOrPut(reply, ::mutableListOf) += id
        }

        ResourceId(id)
    }

    /**
     * The id of a resource the session keeps already, which the client holds.
     */
    fun kept(resource: Any): ResourceId? = lock.withLock {
        ids[ResourceKey(resource)]?.let(::ResourceId)
    }

    /**
     * The key of the resource that a handle of the client stands for, when the session keeps it.
     */
    fun key(id: ResourceId): ResourceKey? = lock.withLock { resources[id.id] }

    ///////////////////////////////////////////////////////////////////////////
    // Taking
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A resource that a program closes, which the session no longer keeps.
     */
    fun forget(resource: Any) {
        lock.withLock {
            val id = ids[ResourceKey(resource)] ?: return
            val _ = unkeep(id)
        }
    }

    /**
     * The resource of a handle that the client closes, which the session no longer keeps. Null
     * when the session does not keep it, like one that the client closes twice.
     */
    fun released(id: Long): Any? = lock.withLock { unkeep(id)?.resource }

    /**
     * What a reply that its client never took leaves to close: the resources that it was the
     * first to hand over. The client left that invocation before the reply, so nothing holds them.
     */
    fun returnedBy(reply: Long): List<Any> = lock.withLock {
        val handed = returned[reply]?.toList() ?: return@withLock emptyList()
        attempts(handed.mapNotNull(::unkeep).map { it.resource })
    }

    /**
     * What an ended invocation leaves to close: its resources that the session does not keep.
     */
    fun unkept(resources: Collection<Any>): List<Any> = lock.withLock {
        if (resources.isEmpty() && refused.isEmpty()) {
            emptyList()
        } else {
            attempts(resources.filter { ResourceKey(it) !in ids })
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Closing
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Closes what the session took. One that refuses is kept, to be tried again.
     */
    suspend fun close(taken: List<Any>) = taken.forEach { resource ->
        val _ = attempt(resource)
    }

    /**
     * Closes a resource that its holder closes itself, a client or a program, then tries again
     * those that refused before. Returns the failure of the close, which goes to that holder. The
     * resource is kept to be tried again, like any other that refused.
     */
    suspend fun closeAsked(resource: Any): Throwable? {
        val earlier = lock.withLock { attempts(emptyList()) }
        val failure = attempt(resource)

        earlier.forEach { other ->
            if (other !== resource) {
                val _ = attempt(other)
            }
        }

        return failure
    }

    /**
     * Every resource, once the connection ends. One still refusing is reported.
     */
    suspend fun closeAll() {
        val all = lock.withLock {
            val all = attempts(resources.values.map { it.resource })

            resources.clear()
            ids.clear()
            origins.clear()
            returned.clear()

            all
        }

        close(all)

        val failures = lock.withLock {
            val failures = refused.toMap()
            refused.clear()
            failures
        }

        failures.forEach { [key, cause] -> onCloseFailure?.invoke(key.resource, cause) }
    }

    // What a close attempts: the resources given, in creation order, the last one first, like
    // nested use. A statement then closes before the connection it runs on. Then those that
    // refused before. Called with the lock held.
    private fun attempts(resources: List<Any>): List<Any> = when {
        refused.isEmpty() -> if (resources.isEmpty()) resources else resources.asReversed()

        else -> (resources.asReversed() + refused.keys.map { it.resource })
            .distinctBy(::ResourceKey)
    }

    // One refusing is kept with its failure. One that closes is no longer.
    private suspend fun attempt(resource: Any): Throwable? {
        val cause = runCatching { closeResource(resource) }.exceptionOrNull()
        val key = ResourceKey(resource)

        lock.withLock {
            if (cause == null) {
                val _ = refused.remove(key)
            } else {
                refused[key] = cause
            }
        }

        return cause
    }

    // The key of a resource that the session stops keeping. Called with the lock held.
    private fun unkeep(id: Long): ResourceKey? {
        val key = resources.remove(id) ?: return null
        val _ = ids.remove(key)

        disown(id)
        key.released = true

        return key
    }

    // The resource no longer belongs to the reply that handed it first. Called with the lock held.
    private fun disown(id: Long) {
        val reply = origins.remove(id) ?: return
        val handed = returned.getValue(reply)

        handed -= id

        if (handed.isEmpty()) {
            val _ = returned.remove(reply)
        }
    }
}
