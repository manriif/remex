package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.client.service.RegisteredService
import shuttle.transport.ClientTransport
import shuttle.utils.concurrent.SpinLock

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
