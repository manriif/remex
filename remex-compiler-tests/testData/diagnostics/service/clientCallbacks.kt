// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.ClientCallback
import remex.annotation.Model
import remex.annotation.Service

@Model
class Row(val id: Int)

@Model
class Query(val text: String)

@Model
class Rows(val rows: Flow<Row>)

enum class Level { Low, High }

// A callback of the client is suspend exactly when its function is. It takes builtins, models and
// enums, and gives one or nothing. What it takes crosses to the client and what it gives comes
// from it, so neither holds a stream. It is a value, so a value may follow it. A nullable one
// defaults to null only.
@Service(id = "test.CallbackService")
interface CallbackService {

    suspend fun confirm(@ClientCallback ask: suspend (String) -> Boolean, name: String): String

    suspend fun report(@ClientCallback progress: suspend (Int, Int?) -> Unit): Int

    suspend fun resolve(@ClientCallback merge: suspend (Row, Row?) -> Row?): Int

    fun scan(@ClientCallback accept: (String) -> Boolean): Int

    <!UNSUPPORTED_CALLBACK!>fun blocking(@ClientCallback ask: suspend (String) -> Boolean): String<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun plain(@ClientCallback ask: (String) -> Boolean): String<!>

    suspend fun queries(@ClientCallback run: suspend (Query) -> Unit): Int

    <!UNSUPPORTED_CALLBACK!>suspend fun streams(@ClientCallback run: suspend (Rows) -> Unit): Int<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun streamed(@ClientCallback open: suspend (Int) -> Rows): Int<!>

    <!UNSUPPORTED_CALLBACK!>suspend fun lists(@ClientCallback sum: suspend (List<Int>) -> Int): Int<!>

    suspend fun levels(@ClientCallback pick: suspend (Level) -> Level?): Int

    suspend fun optional(@ClientCallback report: (suspend (Int) -> Unit)? = null): Int

    <!UNSUPPORTED_CALLBACK!>suspend fun defaulted(
        @ClientCallback report: suspend (Int) -> Unit = {}
    ): Int<!>
}
