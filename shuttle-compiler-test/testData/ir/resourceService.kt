package test

import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.resource.ResourceHandle

// A marker, the server binds it to its concrete type.
interface Connection

class DatabaseConnection(val name: String) : AutoCloseable {

    override fun close() {}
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

// The server takes and returns the concrete resources.
@ServerService(
    DatabaseService::class,
    resources = [ResourceBinding(Connection::class, DatabaseConnection::class)]
)
class DatabaseServerService {

    override fun open(value: String): DatabaseConnection = DatabaseConnection(value)

    override fun name(value: DatabaseConnection): String = value.name

    override fun query(connection: DatabaseConnection, sql: String): Int = sql.length
}

// The client holds their handles.
@ClientService(DatabaseService::class)
abstract class DatabaseClientService
