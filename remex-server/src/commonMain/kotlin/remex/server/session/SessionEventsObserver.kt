package remex.server.session

import remex.server.ServerObserver
import kotlin.time.Duration

internal class SessionEventsObserver<M>(
    private val observer: ServerObserver<M>,
    private val metadata: M,
) : SessionEvents {

    override fun opened(session: Long) = observer.opened(metadata, session)

    override fun invoked(session: Long, invocation: Long) =
        observer.invoked(metadata, session, invocation)

    override fun completed(
        session: Long,
        invocation: Long,
        duration: Duration,
        cause: Throwable?
    ) = observer.completed(metadata, session, invocation, duration, cause)
}