package remex.client.resource

import remex.client.session.ClientSession
import remex.internal.value.ResourceId
import remex.handle.ResourceHandle

/**
 * A handle of a resource the server keeps for one client session.
 * Only its session sends it back, since another one keeps other resources under the same ids.
 */
internal class SessionResourceHandle<T>(
    private val id: ResourceId,
    private val owner: ClientSession
) : ResourceHandle<T> {

    override suspend fun close() = owner.release(id.id)

    // A resource returned twice is the same resource, like a Kotlin object returned twice.
    override fun equals(other: Any?): Boolean =
        other is SessionResourceHandle<*> && other.owner === owner && other.id == id

    override fun hashCode(): Int = id.hashCode()

    // Only the session that received the handle sends it back.
    // Comparing the sessions themselves, a handle of another connection never passes.
    fun idIn(session: ClientSession): ResourceId {
        check(owner === session) { "The resource belongs to another connection" }
        return id
    }
}

/**
 * The interface lives in core for the shared models, but only the client implements it.
 */
internal fun ResourceHandle<*>.idIn(session: ClientSession): ResourceId =
    (this as SessionResourceHandle<*>).idIn(session)
