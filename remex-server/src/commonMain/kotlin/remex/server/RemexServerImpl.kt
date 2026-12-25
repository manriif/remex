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
package remex.server

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import remex.server.resource.ResourceCounter
import remex.server.service.EnvironmentService
import remex.server.service.ServerServiceRegistrarImpl.Companion.services
import remex.server.session.ProgramCache
import remex.server.session.ServerSession
import remex.server.session.SessionEventsObserver
import remex.server.session.SessionOptions
import remex.server.stdlib.RegisteredStdlib
import remex.server.stdlib.StdlibServerService
import remex.stdlib.STDLIB_SERVICE
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.ServerConnection
import remex.transport.ServerTransport
import remex.utils.closeable.AtomicCloseableScope
import remex.utils.concurrent.DefaultDispatcher
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

// How much the binaries a server keeps across its sessions weigh.
private const val PROGRAM_CACHE_BYTES = 64L * 1024 * 1024

@OptIn(RemexTransportApi::class)
internal class RemexServerImpl<M>(
    environment: ServerEnvironmentDefinition<M>,
    transport: ServerTransport<M>,
    coroutineContext: CoroutineContext,
    private val limits: (metadata: M) -> ServerLimits,
    private val blockingDispatcher: CoroutineDispatcher,
    private val observer: ServerObserver<M>?
) : RemexServer,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())

    private val dispatcher =
        coroutineContext[ContinuationInterceptor] as? CoroutineDispatcher ?: DefaultDispatcher

    private val services = environment.services()
    private val counter = ResourceCounter()
    private val programs = ProgramCache(PROGRAM_CACHE_BYTES)

    init {
        coroutineScope.launch {
            transport.connections.collect { connection ->
                coroutineScope.launch { serve(connection) }
            }
        }
    }

    override fun onClose() {
        coroutineScope.cancel("Server is closed")
    }

    override suspend fun join() = coroutineScope.coroutineContext.job.join()

    // A closed connection ends the session quietly. A failure, like a client breaking the
    // protocol, ends it too and reaches the observer. The client sees the connection close.
    private suspend fun serve(connection: ServerConnection<M>) {
        val metadata = connection.metadata
        var session: ServerSession? = null
        var cause: Throwable? = null

        try {
            val options = SessionOptions(
                limits = limits(metadata),
                dispatcher = dispatcher,
                blockingDispatcher = blockingDispatcher,
                programs = programs,
                onCloseFailure = observer?.let { it::closeFailed },
                events = observer?.let { SessionEventsObserver(it, metadata) }
            )

            val stdlib = EnvironmentService<M, StdlibServerService>(RegisteredStdlib) {
                StdlibServerService(options.limits)
            }

            val sessionServices = services + (STDLIB_SERVICE to stdlib)

            session = ServerSession.open(connection, sessionServices, counter, options)
            session?.run()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            cause = failure.takeUnless { it is ConnectionClosedException }
        } finally {
            connection.close()
            observer?.closed(metadata, session?.id, cause)
        }
    }
}
