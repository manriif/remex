# Remex Server

The server of Remex, which runs the programs of its clients against its services. A server is
created from a server environment and a transport, local for clients that it trusts and remote for
the others. [Server](../docs/server.md) tells how to run one.

# Package remex.server

`RemexServer`, its `ServerLimits`, its `ServerObserver`, the definition of a server environment, and
`ExpiredLambdaException`.

# Package remex.server.service

The server services and their registry, which the generated code builds on.

# Package remex.server.function

The registry of the functions of a server service, which the generated code fills.

# Package remex.server.adapter

The readers of arguments and the writers of results that the generated server functions use.

# Package remex.server.composite

The registry of the composites of a server service, and their order.

# Package remex.server.fault

The registry of the faults of a server service, which the generated code fills.
