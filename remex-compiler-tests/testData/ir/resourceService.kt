package test

import remex.adapter.ArgumentsAdapter
import remex.adapter.ResourceAdapter
import remex.annotation.ClientService
import remex.annotation.RemexGeneratedApi
import remex.annotation.ResourceBinding
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.adapter.adapter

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

// What the API writer generates for the function that takes more than one plain value.
@OptIn(RemexGeneratedApi::class)
internal object DatabaseClientServiceSignatures {

    val queryad99b496Input: ArgumentsAdapter =
        ArgumentsAdapter(ResourceAdapter.of<Connection>(), String.adapter)
}
