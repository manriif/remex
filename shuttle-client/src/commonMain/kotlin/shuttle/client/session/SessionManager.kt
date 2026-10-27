package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.client.service.RegisteredService
import shuttle.transport.ClientTransport

// Shares one session between the running invocations.
// Its connection is told when invocations start and stop, the transport decides what to do then.
// A closed session is replaced by a new one at the next invocation.
internal class SessionManager(
    private val transport: ClientTransport,
    private val services: List<RegisteredService>,
    private val coroutineScope: CoroutineScope
) : AutoCloseable {

    private var session: ClientSession? = null
    private var users = 0
    private val mutex = Mutex()

    suspend fun <R> use(block: suspend (ClientSession) -> R): R {
        val session = acquire()

        try {
            return block(session)
        } finally {
            withContext(NonCancellable) {
                release(session)
            }
        }
    }

    override fun close() {
        session?.close()?.also {
            session = null
        }
    }

    private suspend fun acquire(): ClientSession = mutex.withLock {
        val current = session?.takeUnless(ClientSession::closed)
            ?: ClientSession.open(transport, services, coroutineScope)

        if (current !== session) {
            session = current
            users = 0
        }

        if (users++ == 0) {
            current.onActive()
        }

        current
    }

    // Users of a replaced session do not count for the current one.
    private suspend fun release(released: ClientSession) = mutex.withLock {
        if (released === session && --users == 0) {
            released.onIdle()
        }
    }
}
