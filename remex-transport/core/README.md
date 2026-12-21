# Remex Transport Core

The API that every transport of Remex implements: a `ClientTransport` that connects, a
`ServerTransport` that gives the connections of the clients with their metadata, and the
`Connection` that carries messages of primitive values both ways.
[Writing a transport](../../docs/transports/writing-a-transport.md) tells how to write one.

# Package remex.transport

The transports, their connections, and the sinks and sources of their messages.
