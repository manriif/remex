package remex.transport

public interface ClientTransport {

    public suspend fun connect(): ClientConnection
}
