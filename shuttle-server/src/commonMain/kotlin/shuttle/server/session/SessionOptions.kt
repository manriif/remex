package shuttle.server.session

import kotlinx.coroutines.CoroutineDispatcher
import shuttle.server.ServerLimits
import kotlin.time.Duration

// What the server gives each of its sessions.
internal class SessionOptions(
    val limits: ServerLimits,
    val blockingDispatcher: CoroutineDispatcher,
    val programs: ProgramCache,
    val onCloseFailure: (resource: AutoCloseable, cause: Throwable) -> Unit,
    val events: SessionEvents
)

// What a session tells the observer of its server, which knows its connection.
internal interface SessionEvents {

    fun opened(session: Long)

    fun invoked(session: Long, invocation: Long)

    fun completed(session: Long, invocation: Long, duration: Duration, cause: Throwable?)
}
