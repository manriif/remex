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
package remex.server.session

import kotlinx.coroutines.CoroutineDispatcher
import remex.server.ServerLimits
import kotlin.time.Duration

/**
 * What the server gives each of its sessions.
 */
internal class SessionOptions(
    val limits: ServerLimits,
    // The dispatcher of the server. Each invocation runs on one thread of it.
    val dispatcher: CoroutineDispatcher,
    val blockingDispatcher: CoroutineDispatcher,
    val programs: ProgramCache,
    val onCloseFailure: ((resource: Any, cause: Throwable) -> Unit)?,
    val events: SessionEvents?
)

/**
 * What a session tells the observer of its server, which knows its connection.
 */
internal interface SessionEvents {

    fun opened(session: Long)

    fun invoked(session: Long, invocation: Long)

    fun completed(session: Long, invocation: Long, duration: Duration, cause: Throwable?)
}
