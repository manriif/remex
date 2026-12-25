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
package remex.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import remex.client.service.RegisteredService
import remex.transport.ClientTransport
import remex.utils.concurrent.SpinLock

/**
 * Shares one session between the running invocations.
 * Its connection is told when invocations start and stop, the transport decides what to do then.
 * A closed session is replaced by a new one at the next invocation.
 */
internal class SessionManager(
    private val transport: ClientTransport,
    private val services: List<RegisteredService>,
    private val coroutineScope: CoroutineScope
) : AutoCloseable {

    private var session: ClientSession? = null
    private var users = 0

    // The users of the session count without waiting. Opening one waits for the others.
    private val lock = SpinLock()
    private val opening = Mutex()

    suspend fun <R> use(block: suspend (ClientSession) -> R): R {
        val session = acquire()

        try {
            return block(session)
        } finally {
            release(session)
        }
    }

    override fun close() {
        session?.close()?.also {
            session = null
        }
    }

    private suspend fun acquire(): ClientSession = enter() ?: opening.withLock { enter() ?: open() }

    // The current session, used once more, unless it closed.
    private fun enter(): ClientSession? = lock.withLock {
        val current = session?.takeUnless(ClientSession::closed) ?: return null

        if (users++ == 0) {
            current.onActive()
        }

        current
    }

    private suspend fun open(): ClientSession {
        val opened = ClientSession.open(transport, services, coroutineScope)

        lock.withLock {
            session = opened
            users = 1
            opened.onActive()
        }

        return opened
    }

    // Users of a replaced session do not count for the current one.
    private fun release(released: ClientSession) = lock.withLock {
        if (released === session && --users == 0) {
            released.onIdle()
        }
    }
}
