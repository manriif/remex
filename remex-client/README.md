# Remex Client

The client of Remex: the direct calls of the services of a server, and the programs that run on it,
with their DSL. A client is created from a client environment and a transport, as
`RemexClient(AppClientEnvironment(), transport)`. [Programs](../docs/programs.md) tells how to write
a program, and [The client side](../docs/services/client-side.md) what a client gets from a service.

# Package remex.client

`RemexClient`, and the factory of a client environment.

# Package remex.client.program

`ProgramFactory`, which creates the programs of a client.

# Package remex.client.invocable

`Invocable`, a program or a function that the client runs, and the `Call` of one run with its
`CallState`.

# Package remex.client.adapter

The adapters of the builtin values that programs take and return, like `Int.adapter`, and the
adapters that the generated code uses.

# Package remex.client.dsl

The scopes of the program DSL: blocks, control flow, collections, flows, tasks and time.

# Package remex.client.dsl.reference

The members and the operators of the references, which programs call on their values.

# Package remex.client.dsl.flow

The builders of control flow that give a value, like `If` with its `Else`, `When` and `Try`.

# Package remex.client.dsl.literal

`Literal` and `Null`, which turn Kotlin values into references.

# Package remex.client.dsl.range

The ranges and progressions of programs, like `Literal(3) DownTo Literal(1)`.

# Package remex.client.stdlib

`StdlibClientService`, the client side of the stdlib, which writes its inline functions with the
DSL.

# Package remex.client.stdlib.dsl

The functions of the stdlib that programs call, like `Trim`, `Filter` or `JoinToString`, the faults
that they catch and throw, like `NoSuchElementException`, and the literals of its composites, like
`Literal(5.seconds)`.

# Package remex.client.service

The client services and the container of an environment, which the generated code builds on.

# Package remex.client.function

The registry of the functions of a client service, which the generated code fills.

# Package remex.client.composite

The registry of the composites of a client service, which the generated code fills.

# Package remex.client.fault

The registry of the faults of a client service, which the generated code fills.

# Package remex.client.stream

The flows of the client that cross to its server, which the generated code builds.
