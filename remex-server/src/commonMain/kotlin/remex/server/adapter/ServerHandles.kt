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
import remex.handle.ServerHandle
import kotlin.reflect.KClass

/**
 * Returns the handle of an object in a model on the server, like a field of an output or a
 * nested input.
 */
@RemexGeneratedApi
public fun <T> serverHandle(value: Any): ServerHandle<T> = ObjectHandle(value)

/**
 * Returns the object of a handle.
 *
 * @throws IllegalArgumentException if the object is not of [type], the type bound to the marker
 * of the handle
 */
@RemexGeneratedApi
public fun <R : Any> handleValue(handle: ServerHandle<*>, type: KClass<R>): R {
    val value = when (handle) {
        is ObjectHandle<*> -> handle.value
        else -> error("Only the server creates handles")
    }

    require(type.isInstance(value)) { "The handle does not hold a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return value as R
}

private class ObjectHandle<T>(val value: Any) : ServerHandle<T>
