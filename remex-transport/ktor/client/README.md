# Remex Transport Ktor Client

The transport of a client that connects to a Remex server over WebSockets, through a Ktor client. A
dropped socket resumes over another.
[The Ktor transport](../../../docs/transports/ktor.md#when-a-socket-drops) tells how it resumes.

# Package remex.transport.ktor.client

`KtorClientTransport`, which connects to the WebSocket route of a server.
