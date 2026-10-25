package shuttle.transport

import kotlinx.coroutines.flow.Flow

public interface ServerTransport {

    public val connections: Flow<Connection>
}