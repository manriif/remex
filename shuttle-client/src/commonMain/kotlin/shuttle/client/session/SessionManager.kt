package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.client.service.RegisteredService
import shuttle.transport.ClientTransport

// Shares one session between the running invocations.
// It is closed once unused for the transport idle timeout, or when its connection is lost.
// The next invocation then opens a new one.
internal class SessionManager(
    private val transport: ClientTransport,
    private val services: List<RegisteredService>,
    private val coroutineScope: CoroutineScope
) : AutoCloseable {

    private var session: ClientSession? = null
    private var users = 0
    private var pendingRelease: Job? = null
    private val mutex = Mutex()

    suspend fun <R> use(block: suspend (ClientSession) -> R): R {
        val session = acquire()

        try {
            return block(session)
        } finally {
            withContext(NonCancellable) {
                release()
            }
        }
    }

    override fun close() {
        session?.close()
    }

    private suspend fun acquire(): ClientSession = mutex.withLock {
        pendingRelease?.cancel()
        pendingRelease = null

        val current = session?.takeUnless(ClientSession::closed)
            ?: ClientSession.open(transport, services, coroutineScope)

        session = current
        users++
        current
    }

    private suspend fun release() = mutex.withLock {
        users--

        if (users == 0) {
            scheduleRelease()
        }
    }

    private fun scheduleRelease() {
        val idle = session ?: return
        val timeout = transport.idleTimeout

        if (timeout.isInfinite()) {
            return
        }

        pendingRelease = coroutineScope.launch {
            delay(timeout)

            mutex.withLock {
                if (users == 0 && session === idle) {
                    idle.close()
                    session = null
                }
            }
        }
    }
}
