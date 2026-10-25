package shuttle.transport

import kotlin.time.Duration

public interface ClientTransport {

    public val idleTimeout: Duration

    public suspend fun connect(): Connection
}
