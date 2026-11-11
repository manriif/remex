// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

interface Connection

// Shuttle closes resources itself.
<!RESOURCE_CLOSE_FUNCTION!>@Service(id = "test.ResourceService", resources = [Connection::class])<!>
interface ResourceService {

    fun Connection.query(sql: String): Int

    fun Connection.close()
}
