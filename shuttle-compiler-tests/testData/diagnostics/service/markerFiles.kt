// RUN_PIPELINE_TILL: FRONTEND

// FILE: Connection.kt
package test

interface Connection {

    fun close()
}

// FILE: Service.kt
package test

import shuttle.annotation.Service

interface Statement {

    <!RESOURCE_CLOSE_FUNCTION!>fun close()<!>
}

// A checker reports into the file it checks, so a member of a marker written in another file is
// reported on the service, which names the marker.
<!RESOURCE_CLOSE_FUNCTION!>@Service(id = "test.FileService", resources = [Connection::class, Statement::class])<!>
interface FileService
