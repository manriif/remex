// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.ClientCallback
import remex.annotation.Service

// A generic function takes the adapter of each type argument from its caller, the server holding
// their values without knowing their types. It may return a flow of them, have a receiver,
// defaults, and callbacks of the client taking and giving them. A bound, a property and an
// operator are not supported.
@Service(id = "test.GenericFunctionService")
interface GenericFunctionService {

    fun <T> echo(value: T): T

    fun <T> firstOrNull(values: List<T>): T?

    fun <T> gather(count: Int, item: (Int) -> T): List<T>

    fun <T> each(values: List<T>, action: (T?) -> Unit)

    fun <T> stream(value: T, times: Int): Flow<T>

    fun <T> T.twice(): List<T>

    fun <T> pad(value: T, count: Int = 1, other: T = value): List<T>

    suspend fun <T> ask(value: T, @ClientCallback check: suspend (T) -> Boolean): T?

    <!UNSUPPORTED_GENERIC_FUNCTION!>fun <T : Comparable<T>> max(values: List<T>): T<!>

    <!UNSUPPORTED_GENERIC_FUNCTION!>val <T> List<T>.head: T<!>

    <!UNSUPPORTED_GENERIC_FUNCTION!>operator fun <T> List<T>.plus(value: T): List<T><!>
}
