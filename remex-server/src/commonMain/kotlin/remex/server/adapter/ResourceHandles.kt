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
package remex.server.adapter

import remex.annotation.RemexGeneratedApi
import remex.handle.ResourceHandle
import remex.server.SuspendCloseable
import remex.server.resource.checkResource
import remex.server.resource.closeResource
import kotlin.reflect.KClass

/**
 * Returns the handle of a resource in a model on the server, like a field of an output or a
 * nested input. The client receives a handle of its own connection in its place.
 *
 * @param resource an [AutoCloseable] or a [SuspendCloseable]
 * @throws IllegalArgumentException if the resource is neither
 */
@RemexGeneratedApi
public fun <T> resourceHandle(resource: Any): ResourceHandle<T> {
    checkResource(resource)
    return ServerResourceHandle(resource)
}

/**
 * Returns the resource of a handle that the server holds.
 *
 * @throws IllegalArgumentException if the resource is not of [type], the type bound to the marker
 * of the handle
 */
@RemexGeneratedApi
public fun <R : Any> resource(handle: ResourceHandle<*>, type: KClass<R>): R {
    val resource = when (handle) {
        is ServerResourceHandle<*> -> handle.resource
        else -> error("The handle belongs to a client, the server only holds its own")
    }

    require(type.isInstance(resource)) { "The resource is not a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return resource as R
}

// Closing it closes the resource. Remex closes it again quietly, at most.
private class ServerResourceHandle<T>(val resource: Any) : ResourceHandle<T> {

    override suspend fun close() = closeResource(resource)
}
