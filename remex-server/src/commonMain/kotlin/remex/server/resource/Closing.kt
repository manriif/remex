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
package remex.server.resource

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import remex.server.SuspendCloseable

/**
 * Whether the object is a resource: one that closes, in place or by suspending.
 */
internal fun Any.isResource(): Boolean = this is AutoCloseable || this is SuspendCloseable

/**
 * The plugin refuses to bind another class to a resource marker. So only an adapter written by
 * hand fails here, where its object enters Remex and not when it is closed.
 */
internal fun checkResource(value: Any) = require(value.isResource()) {
    "${value::class.simpleName} is not a resource, it is neither AutoCloseable nor SuspendCloseable"
}

/**
 * Closes a resource the way its class closes. A suspending close is never cancelled: the
 * invocation or the session that held the resource may be, and nothing closes a resource again
 * after a close that gave up.
 */
internal suspend fun closeResource(resource: Any) {
    when (resource) {
        is SuspendCloseable -> withContext(NonCancellable) { resource.close() }
        is AutoCloseable -> resource.close()
        else -> error("${resource::class.simpleName} is not a resource")
    }
}
