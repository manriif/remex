# Recommendations

How to shape a library of services, a service and a program so that they stay easy to use and to
change. Remex accepts the other ways too: these are choices, not rules. [Things to
know](things-to-know.md) lists what goes wrong, and each guide develops its topic.

## A library

- **Put the functions of a library on an object.** A function of a service becomes a function of
  every client and of every program, like `client.open(...)` and `Open(...)`. Nothing in these
  names tells the library, and two libraries that declare the same function are told apart by
  their imports alone. An object that the library declares gives every call its name:

  ```kotlin
  // The name that every call of the library starts with
  object Vault

  @Service(id = "vault.VaultService")
  interface VaultService {

      fun Vault.names(): List<String>

      fun Vault.sizeOf(name: String): Int
  }
  ```

  ```kotlin
  // A direct call takes the client as its context
  val names = context(client) { Vault.names() }

  // A program starts each call with the object
  val total by client.programs.creating(output = Int.adapter) {
      Vault.SizeOf(Literal("photos")) + Vault.SizeOf(Literal("notes"))
  }
  ```

  The server service takes the object as the `receiver` of each function, and has no use for it.
  The cost is the `context(client)` around a direct call. [Services](services.md#calling-it) tells
  how each kind of member is called.
- **Start the id of a service with the name of the library**, like `vault.VaultService`. The id
  is all that tells two services apart, whatever the packages of their interfaces. So the ids of
  two libraries must differ in an application that uses both.
- **Ship the services, and leave the environments to the application.**
  [Environments](services/environments.md#libraries) tells what a library ships, and why. An open
  server service lets the application add its own checks, as [The server
  side](services/server-side.md#sharing-or-extending-a-server-service) tells.

## A service

- **Keep each function small, and let programs compose them.** A function that does one thing
  serves every client. A client that needs a sequence writes it as a program, which crosses once
  whatever its length. So the server takes no function for each sequence, which it would then keep
  for the clients that call it. [Concepts](concepts.md#programs) tells what a program may hold.
- **Grow a service by adding to it.** A new function, or a last parameter with a default, serves
  the newer clients and leaves the older ones working.
  [Evolution](services/evolution.md#what-a-server-may-add) lists what a server may add.

## A program

- **Hold each program in a property, and run it with each input.**
  [Programs](programs.md#things-to-know) tells what a program created at each call costs.
- **Store with `by` what the program reads more than once.**
  [References](programs/references.md#by-or-) tells what is read again otherwise.
- **Return what the caller reads, and nothing more.** What a program reads stays on the server,
  and only its result crosses. [The values that cross](services/values.md#collections) compares a
  search as a direct call and as a program.
