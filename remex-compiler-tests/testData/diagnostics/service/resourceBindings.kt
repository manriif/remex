// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.FunctionInput
import remex.annotation.ResourceBinding
import remex.annotation.ServerService
import remex.annotation.Service
import remex.resource.ResourceHandle

interface Connection

interface Statement

interface Unknown

class DatabaseConnection : AutoCloseable {

    override fun close() {}
}

@FunctionInput
class Foreign(val statement: ResourceHandle<Unknown>)

// A handle must name a resource of the service.
@Service(id = "test.ForeignService")
interface ForeignService {

    <!UNDECLARED_RESOURCE!>fun readForeign(foreign: Foreign): Int<!>
}

@Service(id = "test.DatabaseService", resources = [Connection::class, Statement::class])
interface DatabaseService {

    fun Connection.query(sql: String): Int
}

// Each resource of the service is bound once, to a resource of the service.
<!MISSING_BINDING!>@ServerService(
    DatabaseService::class,
    resources = [
        ResourceBinding(Connection::class, DatabaseConnection::class),
        <!DUPLICATE_BINDING!>ResourceBinding(Connection::class, DatabaseConnection::class)<!>,
        <!UNKNOWN_BINDING!>ResourceBinding(Unknown::class, DatabaseConnection::class)<!>
    ]
)<!>
class DatabaseServerService {

    override fun query(receiver: DatabaseConnection, sql: String): Int = sql.length
}
