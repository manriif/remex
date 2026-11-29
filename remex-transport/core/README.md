# Remex Transport Core

The API that every transport of Remex implements: a `ClientTransport` that connects, a
`ServerTransport` that gives the connections of the clients with their metadata, and the
`Connection` that carries messages of primitive values both ways.
[Transports](../../docs/transports.md#writing-a-transport) tells how to write one.

# Package remex.transport

The transports, their connections, and the sinks and sources of their messages.
