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
package remex.transport.ktor.server

import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.websocket.WebSocketSession
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import remex.transport.RemexTransportApi
import remex.transport.ServerConnection
import remex.transport.ktor.internal.Handshake
import remex.transport.ktor.internal.TOKEN_SIZE
import remex.transport.ktor.internal.WebSocketConnection
import remex.transport.ktor.internal.receiveHandshake
import remex.transport.ktor.internal.sendEnd
import remex.transport.ktor.internal.welcome
import remex.utils.closeable.AtomicCloseableScope
import remex.utils.concurrent.DefaultDispatcher
import kotlin.time.Duration
import kotlin.uuid.Uuid

internal const val DEFAULT_MAX_MESSAGE_SIZE = 16L * 1024 * 1024

/**
 * The transport that [KtorServerTransport] creates.
 *
 * Each connection lives in a child of the job of the transport, so closing the transport ends them
 * all without a list to guard. The connections that a client may resume are kept by their token.
 */
internal class KtorServerTransportImpl<M>(
    private val maxMessageSize: Long,
    private val resumeTimeout: Duration
) : KtorServerTransport<M>,
    AtomicCloseableScope() {

    private val job = SupervisorJob()
    private val transportScope = CoroutineScope(job + DefaultDispatcher)
    private val accepted = Channel<ServerConnection<M>>(Channel.UNLIMITED) { it.close() }
    private val resumable = mutableMapOf<Uuid, KtorConnectionImpl>()
    private val mutex = Mutex()

    @RemexTransportApi
    override val connections: Flow<ServerConnection<M>> = accepted.receiveAsFlow()

    // A hello without token opens a connection, one with the token of a connection resumes it.
    override suspend fun serve(session: DefaultWebSocketServerSession, metadata: M) {
        session.maxFrameSize = maxMessageSize

        val hello = session.receiveHandshake()

        // A new connection sent nothing yet, so a hello telling otherwise would never attach to
        // the connection that it opens.
        check(hello.token.isNotEmpty() || hello.received == 0L) {
            "A hello that opens a connection tells ${hello.received} received messages"
        }

        val connection = if (hello.token.isEmpty()) {
            open(metadata)
        } else {
            resumed(hello.token)
        }

        if (connection == null) {
            session.sendEnd()
        } else {
            connection.serve(session, hello)
        }
    }

    private suspend fun open(metadata: M): KtorConnectionImpl? {
        val token = Uuid.random()
        val connection = KtorConnectionImpl(token, metadata, Job(job))

        mutex.withLock { resumable[token] = connection }

        return connection.takeIf { accepted.trySend(it).isSuccess }
    }

    private suspend fun resumed(token: ByteArray): KtorConnectionImpl? {
        if (token.size != TOKEN_SIZE) {
            return null
        }

        return mutex.withLock { resumable[Uuid.fromByteArray(token)] }?.takeUnless { it.closed }
    }

    override fun onClose() {
        accepted.close()
        job.cancel()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Connection
    ///////////////////////////////////////////////////////////////////////////

    private inner class KtorConnectionImpl(
        private val id: Uuid,
        override val metadata: M,
        private val life: CompletableJob
    ) : WebSocketConnection(id.toByteArray()),
        ServerConnection<M> {

        init {
            life.invokeOnCompletion { close() }
        }

        suspend fun serve(session: WebSocketSession, hello: Handshake) {
            attach(session, hello) { session.welcome(token, it) }
            read(session)
        }

        // The client has resumeTimeout to resume over another socket. What it sent meanwhile is
        // of no use then, so the connection closes.
        override fun lost(attachment: Long) {
            scope.launch {
                delay(resumeTimeout)

                if (!resumed(after = attachment)) {
                    close()
                }
            }
        }

        // A closed connection can no longer resume.
        override fun onClose() {
            super.onClose()

            val _ = life.complete()
            transportScope.launch { mutex.withLock { resumable.remove(id) } }
        }
    }
}
