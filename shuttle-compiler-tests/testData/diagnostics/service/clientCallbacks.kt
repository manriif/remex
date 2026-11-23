// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientCallback
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.Service

@FunctionTransfer
class Row(val id: Int)

@FunctionInput
class Query(val text: String)

// A callback of the client is suspend exactly when its function is. It takes builtins and models,
// which leave the server like an output, and gives one or nothing. It is a value, so a value may
// follow it.
@Service(id = "test.CallbackService")
interface CallbackService {

    suspend fun confirm(@ClientCallback ask: suspend (String) -> Boolean, name: String): String

    suspend fun report(@ClientCallback progress: suspend (Int, Int?) -> Unit): Int

    suspend fun resolve(@ClientCallback merge: suspend (Row, Row?) -> Row?): Int

    fun scan(@ClientCallback accept: (String) -> Boolean): Int

    <!UNSUPPORTED_CALLBACK!>fun blocking(@ClientCallback ask: suspend (String) -> Boolean): String<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun plain(@ClientCallback ask: (String) -> Boolean): String<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun queries(@ClientCallback run: suspend (Query) -> Unit): Int<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun lists(@ClientCallback sum: suspend (List<Int>) -> Int): Int<!>
}
