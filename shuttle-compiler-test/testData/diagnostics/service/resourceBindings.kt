// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.resource.ResourceHandle

interface Connection

interface Statement

interface Unknown

class DatabaseConnection : AutoCloseable {

    override fun close() {}
}

@FunctionInput
class Foreign(val statement: ResourceHandle<Unknown>)

// A handle must name a resource of the service.
<!UNDECLARED_RESOURCE!>@Service(id = "test.ForeignService")<!>
interface ForeignService {

    fun readForeign(foreign: Foreign): Int
}

@Service(id = "test.DatabaseService", resources = [Connection::class, Statement::class])
interface DatabaseService {

    fun Connection.query(sql: String): Int
}

// Each resource of the service is bound once, to a resource of the service.
<!DUPLICATE_RESOURCE_BINDING, MISSING_RESOURCE_BINDING, UNKNOWN_RESOURCE_BINDING!>@ServerService(
    DatabaseService::class,
    resources = [
        ResourceBinding(Connection::class, DatabaseConnection::class),
        ResourceBinding(Connection::class, DatabaseConnection::class),
        ResourceBinding(Unknown::class, DatabaseConnection::class)
    ]
)<!>
class DatabaseServerService {

    override fun query(receiver: DatabaseConnection, sql: String): Int = sql.length
}
