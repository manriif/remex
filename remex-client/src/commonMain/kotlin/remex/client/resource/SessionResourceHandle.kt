package remex.client.resource

import remex.client.session.ClientSession
import remex.internal.value.ResourceId
import remex.handle.ResourceHandle
import remex.transport.ConnectionClosedException

/**
 * A handle of a resource the server keeps for one client session.
 * Only its session sends it back, since another one keeps other resources under the same ids.
 */
internal class SessionResourceHandle<T>(
    private val id: ResourceId,
    private val owner: ClientSession
) : ResourceHandle<T> {

    // The close of a dead handle fails like a call that passes it: its session closed the
    // resource, but nothing tells how that went. The check is here and not left to the session,
    // whose failure after a closed client is the cancellation of its reader. Thrown to a caller
    // that nobody cancelled, it would end that caller silently.
    override suspend fun close() {
        if (owner.closed) {
            dead()
        }

        owner.release(id.id)
    }

    // A resource returned twice is the same resource, like a Kotlin object returned twice.
    override fun equals(other: Any?): Boolean =
        other is SessionResourceHandle<*> && other.owner === owner && other.id == id

    override fun hashCode(): Int = id.hashCode()

    // Only the session that received the handle sends it back. Comparing the sessions themselves,
    // a handle of another connection never passes. The handle of a connection that ended fails
    // like a call on that connection, since the server closed its resource. The handle of a
    // connection that lives is the one of another client, a mistake of the caller.
    fun idIn(session: ClientSession): ResourceId {
        if (owner === session) {
            return id
        }

        if (owner.closed) {
            dead()
        }

        error("The resource belongs to another connection")
    }

    private fun dead(): Nothing =
        throw ConnectionClosedException("The connection that gave the resource is closed")
}

/**
 * The interface lives in core for the shared models, but only the client implements it.
 */
internal fun ResourceHandle<*>.idIn(session: ClientSession): ResourceId =
    (this as SessionResourceHandle<*>).idIn(session)
