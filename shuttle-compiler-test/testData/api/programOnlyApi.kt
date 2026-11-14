// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.ProgramOnly
import shuttle.annotation.Service

interface Connection {

    <!RESOURCE_CLOSE_FUNCTION!>fun close()<!>
}

// Only programs call the members of a program-only marker.
@ProgramOnly
interface Statement {

    fun step(): Boolean
}

// trim, size and the members of Statement get no direct call. version and the members of
// Connection get one.
@Service(id = "test.TextService", resources = [Connection::class, Statement::class])
interface TextService {

    @ProgramOnly
    fun String.trim(): String

    @ProgramOnly
    val String.size: Int

    fun version(): String
}

@ClientService(TextService::class)
class TextClientService
