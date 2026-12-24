# Environments

How an application lists the services that it offers or calls, how a service uses another one,
and how a library shares its services. [The server side](server-side.md) and [The client
side](client-side.md) tell about the classes that an environment lists.

An environment is an interface that lists services. The server has one, with the services that it
offers. The client has one, with the services that it calls. Both are empty interfaces: the
compiler plugin gives each one a companion that creates it.

## Table of contents

- [The client environment](#the-client-environment)
- [The server environment](#the-server-environment)
- [Dependencies](#dependencies)
- [Libraries](#libraries)
- [Things to know](#things-to-know)

## The client environment

```kotlin
@ClientEnvironment(NotesClientService::class, SearchClientService::class)
interface AppClientEnvironment
```

```kotlin
val client = RemexClient(AppClientEnvironment(), transport)
```

`AppClientEnvironment()` takes one parameter per client service, named after its class. A client
service whose class needs no argument is the default of its parameter. One that needs arguments
is passed:

```kotlin
val client = RemexClient(
    AppClientEnvironment(notesClientService = NotesClientService(settings)),
    transport
)
```

The environment is the type of the client, `RemexClient<AppClientEnvironment>`. It decides which
direct calls the client has, and which functions its programs call.

## The server environment

```kotlin
@ServerEnvironment(NotesServerService::class, SearchServerService::class)
interface AppServerEnvironment
```

```kotlin
val server = RemexServer.local(
    AppServerEnvironment(notesServerService = { NotesServerService(store) }),
    transport
)
```

`AppServerEnvironment()` takes one parameter per server service too, but each one is a function.
The server calls it for each connection, with the metadata of that connection, and uses the
instance that it returns for the session. So a function decides what a connection shares:

```kotlin
// One instance per connection, built from who connected
AppServerEnvironment(notesServerService = { user -> NotesServerService(storeOf(user)) })

// One instance for every connection
val notes = NotesServerService(store)
AppServerEnvironment(notesServerService = { notes })
```

A server service whose class needs no argument has a default function, which gives one instance
to every session. An environment with a single service takes its function as a trailing lambda,
as in `AppServerEnvironment { NotesServerService(store) }`.

The metadata is what the transport knows of a client, like the user that a route authenticated.
[Services per connection](../server/services-per-connection.md) shows how to use it.

## Dependencies

A service that uses the composites, the resources or the handles of another service lists it in
`dependencies`, and so does a service whose functions throw the exceptions of another one. Its
server service and its client service list the matching classes.

```kotlin
// NotesService declares the resource Notebook
@Service(id = "app.Search", dependencies = [NotesService::class])
interface SearchService {

    fun Notebook.index(): Int
}

@ServerService(SearchService::class, dependencies = [NotesServerService::class])
class SearchServerService {

    override fun index(receiver: FileNotebook): Int = receiver.index()
}

@ClientService(SearchService::class, dependencies = [NotesClientService::class])
class SearchClientService
```

The server service of the dependency binds its markers, so `SearchServerService` takes the
`FileNotebook` that `NotesServerService` bound. A function of `SearchService` that throws an
exception of the notes crosses as the [fault](faults.md#faults-and-exceptions) of `NotesService`
that recognizes it. A dependency is how a service builds on another one: a service does not
extend another service.

## Libraries

A library that ships a service ships three things: the service with its models, an open server
service, and the client service. It leaves both environments to the application, which lists the
services of the library beside its own:

```kotlin
// In the application
@ClientEnvironment(NotesClientService::class, AppClientService::class)
interface AppClientEnvironment
```

The reason is what a module sees. A compiler plugin cannot search a library for annotated classes.
So a module knows the composites of the services that it declares, implements or lists in an
environment, with their dependencies, and no others. An environment that a library ships does not
count for the module that uses the library.

## Things to know

- **The standard library is always part of both environments.** Every program calls its
  functions, so no environment lists it.
- **A server environment kept in a `val` names the metadata type of its transport**, like `val
  environment: ServerEnvironmentDefinition<Unit> = AppServerEnvironment { service }`. Kotlin
  cannot infer that type from the environment alone. Passed straight to `RemexServer.local` or
  `remote`, the environment takes the type of the transport.
- **A model that holds a composite of a library needs an environment in its own module.** Without
  one, the module does not know the composite, and the compiler plugin reports the model. List the
  client or the server service of the library in an environment of the module.
- **A dependency that is declared must be implemented.** A server service that leaves out the
  server service of a dependency does not compile, and neither does one that lists a class that
  implements no dependency.
- **A dependency adds its parameter to the server environment, before the listed services.** An
  environment that lists `SearchServerService` alone takes the function of `NotesServerService`
  first. So a trailing lambda is always the function of the last listed service, and a function
  passed in parentheses without a name goes to a dependency. Name the functions in parentheses,
  as in `SearchServerEnvironment(notesServerService = { notes }) { search }`.
- **One service has one implementation per environment.** Two server services, or two client
  services, of the same service in one environment are refused.
