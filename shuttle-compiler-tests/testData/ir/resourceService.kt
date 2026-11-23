package test

import shuttle.annotation.ClientService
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

@Service(
    id = "test.DatabaseService",
    resources = [Connection::class]
)
interface DatabaseService {

    fun open(value: String): Connection

    fun Connection.name(): String

    fun Connection.query(sql: String): Int
}

// The server takes and returns the concrete resources.
@ServerService(
    DatabaseService::class,
    resources = [ResourceBinding(Connection::class, DatabaseConnection::class)]
)
class DatabaseServerService {

    override fun open(value: String): DatabaseConnection = DatabaseConnection(value)

    override fun name(receiver: DatabaseConnection): String = receiver.name

    override fun query(receiver: DatabaseConnection, sql: String): Int = sql.length
}

// The client holds their handles.
@ClientService(DatabaseService::class)
class DatabaseClientService

// What the API writer generates for the inputs crossing through models.
internal object DatabaseClientServiceSignatures {

    @FunctionInput
    class Queryad99b496Input(val receiver: ResourceHandle<Connection>, val sql: String)
}
