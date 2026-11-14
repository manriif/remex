// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionOutput
import shuttle.annotation.HandleBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.handle.ServerHandle

interface Row {

    fun index(): Int
}

interface Cursor

interface Unknown

class ServerRow

@FunctionOutput
class Found(val rows: List<ServerHandle<Unknown>>)

// A server handle must name a handle of the service, at any depth.
@Service(id = "test.FoundService")
interface FoundService {

    <!UNDECLARED_HANDLE!>fun find(name: String): Found<!>
}

@Service(id = "test.RowService", handles = [Row::class, Cursor::class])
interface RowService

// Each handle of the service is bound once, to a handle of the service.
<!MISSING_BINDING!>@ServerService(
    RowService::class,
    handles = [
        HandleBinding(Row::class, ServerRow::class),
        <!DUPLICATE_BINDING!>HandleBinding(Row::class, ServerRow::class)<!>,
        <!UNKNOWN_BINDING!>HandleBinding(Unknown::class, ServerRow::class)<!>
    ]
)<!>
class RowServerService {

    override fun index(receiver: ServerRow): Int = 0
}
