package shuttle.database

import kotlinx.coroutines.CompletableDeferred
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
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

@Service(
    id = "test.DatabaseService",
    functions = [Function("open", String::class, Connection::class)],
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
