// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model
import remex.annotation.ResourceBinding
import remex.annotation.ServerService
import remex.annotation.Service
import remex.handle.ResourceHandle
import remex.server.SuspendCloseable

interface Connection

interface Statement

interface Unknown

interface Stream

interface Plain

class DatabaseConnection : AutoCloseable {

    override fun close() {}
}

class StoredStream : SuspendCloseable {

    override suspend fun close() {}
}

class PlainObject

// A class cannot close both ways: its two close would differ only by suspend.
class Both : AutoCloseable, SuspendCloseable {

    override fun <!CONFLICTING_INHERITED_MEMBERS!>close<!>() {}
}

@Model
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

@Service(id = "test.StorageService", resources = [Stream::class, Plain::class])
interface StorageService {

    fun Stream.size(): Int
}

// The server closes a resource, so its class closes, in place or by suspending.
@ServerService(
    StorageService::class,
    resources = [
        ResourceBinding(Stream::class, StoredStream::class),
        <!UNCLOSEABLE_BINDING!>ResourceBinding(Plain::class, PlainObject::class)<!>
    ]
)
class StorageServerService {

    override fun size(receiver: StoredStream): Int = 0
}
