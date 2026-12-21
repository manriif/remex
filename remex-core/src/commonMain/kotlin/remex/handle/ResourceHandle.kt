package remex.handle

import remex.annotation.RemexGeneratedApi

/**
 * A resource that the server keeps for a client, typed by the resource marker that its service
 * declares. A direct call that returns a resource gives one, and a model holds one in a field.
 *
 * ```kotlin
 * val notebook: ResourceHandle<Notebook> = client.open("drafts")
 *
 * // Passed back to the members of the marker
 * client.add(notebook, "Ideas")
 *
 * notebook.close()
 * ```
 *
 * It is valid while the connection that opened it lives. Passed to a call after that connection
 * ended, it fails with a `ConnectionClosedException`. Only Remex creates handles.
 *
 * @param T the resource marker
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ResourceHandle<out T> {

    /**
     * Closes the resource on the server, which no longer keeps it, and suspends until the server
     * closed it. So a normal return always means that the resource is closed.
     *
     * A close that fails on the server throws here what a failing call throws: the fault that a
     * service declares for the failure, or the one of the standard library that fits it. The
     * handle is spent either way, and the server tries to close the resource again later.
     *
     * A connection that ended before the server answered fails the close too, with a
     * `ConnectionClosedException`. The server closes the resource when the connection ends, but
     * the client cannot know whether that close succeeded.
     */
    public suspend fun close()
}
