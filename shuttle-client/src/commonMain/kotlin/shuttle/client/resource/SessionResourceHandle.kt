package shuttle.client.resource

import shuttle.client.session.ClientSession
import shuttle.resource.ResourceHandle

// A handle of a resource the server keeps for one client session.
internal class SessionResourceHandle<T>(
    override val session: Long,
    override val id: Long,
    private val owner: ClientSession
) : ResourceHandle<T> {

    override suspend fun close() = owner.release(id)
}
