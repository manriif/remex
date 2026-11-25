package remex.resource

import remex.annotation.RemexGeneratedApi

// A resource the server keeps for a client, typed by the marker its service declares.
// It is valid while the connection that opened it lives. Only Remex creates handles.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ResourceHandle<out T> {

    // Closes the resource on the server, which no longer keeps it.
    // A resource of a lost connection is already closed.
    public suspend fun close()
}
