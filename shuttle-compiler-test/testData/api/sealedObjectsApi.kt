// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Service

// A sealed hierarchy whose cases are all objects crosses as the position of its object. Each
// gets its objects, literals, Is and When, a companion standing for its whole class.
sealed class Code {

    sealed class ERROR : Code() {

        data object RETRY : ERROR()

        companion object : ERROR()
    }

    data object OK : Code()
}

// A second hierarchy, whose When gets its own JVM name.
sealed interface Prefix {

    data object Main : Prefix

    data object Temp : Prefix
}

@Service(id = "test.CodeService")
interface CodeService {

    fun code(value: Int): Code

    fun prefix(code: Code): Prefix
}

@ClientService(CodeService::class)
class CodeClientService
