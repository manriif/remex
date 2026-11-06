// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Service
import shuttle.resource.ResourceHandle

interface Connection

@FunctionInput
class Query(val connection: ResourceHandle<Connection>, val sql: String)

// An extension of a resource receives its handle first. Shuttle closes resources itself.
<!RESOURCE_CLOSE_FUNCTION!>@Service(
    id = "test.ResourceService",
    extensions = [
        Function("query", Query::class, Int::class),
        Function("close", Connection::class, Unit::class)
    ],
    resources = [Connection::class]
)<!>
interface ResourceService
