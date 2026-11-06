package shuttle.resource

import shuttle.annotation.ShuttleGeneratedApi

// A resource the server keeps for a client, typed by the marker its service declares.
// It is valid while the connection that opened it lives. Only Shuttle creates handles.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ResourceHandle<T> {

    @ShuttleGeneratedApi
    public val session: Long

    @ShuttleGeneratedApi
    public val id: Long

    // Closes the resource on the server, which no longer keeps it.
    // A resource of a lost connection is already closed.
    public suspend fun close()
}
