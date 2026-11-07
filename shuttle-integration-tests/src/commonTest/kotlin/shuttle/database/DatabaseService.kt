package shuttle.database

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.resource.ResourceHandle

// The resource as shared code names it. Only the server knows its concrete type.
interface Connection

// The concrete resource, which tells when it is closed.
class DatabaseConnection(val name: String) : AutoCloseable {

    val closed = CompletableDeferred<Unit>()

    override fun close() {
        val _ = closed.complete(Unit)
    }
}

@FunctionInput
class Query(val connection: ResourceHandle<Connection>, val sql: String)

// A handle below the top of an input, and one in an output model.
@FunctionInput
class Statement(val query: Query, val times: Int)

@FunctionTransfer
class Session(val connection: ResourceHandle<Connection>, val name: String)

// Handles in flow elements, emitted by a server function and read by another.
@FunctionInput
class Connecting(val count: Int, val sink: FlowCollector<Session>)

@FunctionInput
class Sessions(val sessions: Flow<Session>)

// Nullable handles: a field, a nested nullable model holding one, and an output field.
@FunctionInput
class Maybe(val connection: ResourceHandle<Connection>?, val fallback: String)

@FunctionInput
class Optionally(val query: Query?, val otherwise: Int)

@FunctionOutput
class Found(val connection: ResourceHandle<Connection>?)

@Service(
    id = "test.DatabaseService",
    functions = [
        Function("open", String::class, Connection::class),
        Function("connect", String::class, Session::class),
        Function("run", Statement::class, Int::class),
        Function("connectAll", Connecting::class, Unit::class, suspend = true),
        Function("names", Sessions::class, String::class, suspend = true),
        Function("nameOr", Maybe::class, String::class),
        Function("measure", Optionally::class, Int::class),
        Function("find", String::class, Found::class)
    ],
    extensions = [
        Function("name", Connection::class, String::class),
        Function("query", Query::class, Int::class)
    ],
    resources = [Connection::class]
)
interface DatabaseService

@ProgramInput
class Name(val value: String)

@ProgramInput
class Use(val connection: ResourceHandle<Connection>)

@ProgramOutput
class Named(val name: String)

@ProgramOutput
class Opened(val connection: ResourceHandle<Connection>)

// Handles in the elements of a client collector and of a client flow.
@ProgramInput
class Collect(val count: Int, val opened: FlowCollector<Opened>)

@ProgramInput
class Uses(val uses: Flow<Use>)

@ProgramInput
class MaybeUse(val connection: ResourceHandle<Connection>?)

@ProgramOutput
class MaybeOpened(val connection: ResourceHandle<Connection>?)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

// Keeps every connection it opens, so tests can see which ones are closed.
@ServerService(
    DatabaseService::class,
    resources = [ResourceBinding(Connection::class, DatabaseConnection::class)]
)
class DatabaseServerService {

    val opened = mutableListOf<DatabaseConnection>()

    override fun open(value: String): DatabaseConnection =
        DatabaseConnection(value).also(opened::add)

    override fun name(value: DatabaseConnection): String = value.name

    override fun query(connection: DatabaseConnection, sql: String): Int = sql.length

    override fun connect(value: String): Session = Session(open(value).asHandle(), value)

    override fun run(query: Query, times: Int): Int =
        query.sql.length * times + query.connection.resource.name.length

    override suspend fun connectAll(count: Int, sink: FlowCollector<Session>) {
        repeat(count) { sink.emit(connect("db$it")) }
    }

    override fun nameOr(connection: DatabaseConnection?, fallback: String): String =
        connection?.name ?: fallback

    override fun measure(query: Query?, otherwise: Int): Int =
        query?.let { it.sql.length + it.connection.resource.name.length } ?: otherwise

    override fun find(value: String): Found = Found(value.takeIf { it.isNotEmpty() }?.let {
        open(it).asHandle()
    })

    override suspend fun names(sessions: Flow<Session>): String =
        sessions.fold("") { names, session ->
            names + session.connection.resource.name
        }
}

@ServerEnvironment(DatabaseServerService::class)
interface DatabaseServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(DatabaseService::class)
abstract class DatabaseClientService

@ClientEnvironment(DatabaseClientService::class)
interface DatabaseClientEnvironment
