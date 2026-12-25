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
