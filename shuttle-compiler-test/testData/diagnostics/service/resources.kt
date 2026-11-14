// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

interface Connection

// Shuttle closes resources itself.
@Service(id = "test.ResourceService", resources = [Connection::class])
interface ResourceService {

    fun Connection.query(sql: String): Int

    <!RESOURCE_CLOSE_FUNCTION!>fun Connection.close()<!>
}
