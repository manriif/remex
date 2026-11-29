package remex.handle

import remex.annotation.RemexGeneratedApi

/**
 * A resource that the server keeps for a client, typed by the resource marker that its service
 * declares.
 *
 * It is valid while the connection that opened it lives. Only Remex creates handles.
 *
 * @param T the resource marker
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ResourceHandle<out T> {

    /**
     * Closes the resource on the server, which no longer keeps it. The resource of a lost
     * connection is already closed.
     */
    public suspend fun close()
}
