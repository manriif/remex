// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientCallback
import shuttle.annotation.Service

// A generic function takes the adapter of each type argument from its caller, the server holding
// their values without knowing their types. Bounds, receivers, defaults and callbacks are not
// supported yet.
@Service(id = "test.GenericFunctionService")
interface GenericFunctionService {

    fun <T> echo(value: T): T

    fun <T> firstOrNull(values: List<T>): T?

    fun <T> gather(count: Int, item: (Int) -> T): List<T>

    <!UNSUPPORTED_GENERIC_FUNCTION!>fun <T : Comparable<T>> max(values: List<T>): T<!>

    <!UNSUPPORTED_GENERIC_FUNCTION!>fun <T> T.twice(): List<T><!>

    <!UNSUPPORTED_GENERIC_FUNCTION!>fun <T> pad(value: T, count: Int = 1): List<T><!>

    <!UNSUPPORTED_GENERIC_FUNCTION!>suspend fun <T> ask(value: T, @ClientCallback check: suspend (Int) -> Boolean): T<!>
}
