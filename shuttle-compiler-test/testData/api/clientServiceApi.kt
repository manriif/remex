// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Receiver
import shuttle.annotation.Service
import shuttle.fault.Exception
import shuttle.fault.IllegalStateException

@FunctionInput
@Receiver
class Range(val start: Int, val end: Int)

@FunctionInput
class Query(val text: String, val limit: Int?)

@FunctionOutput
class Page(val items: Int, val last: Boolean)

@Fault
class Failure(message: String?) : IllegalStateException(message)

@Fault
class Timeout : Exception("timeout")

// Named like the library exception it stands for.
@Fault
class SQLiteException(val code: Int) : Exception("SQLite error $code")

@Service(
    id = "test.ApiService",
    functions = [
        Function("ping", Unit::class, Unit::class),
        Function("twice", Int::class, Int::class),
        Function("size", Range::class, Int::class),
        Function("search", Query::class, Page::class, suspend = true)
    ],
    faults = [Failure::class, Timeout::class, SQLiteException::class]
)
interface ApiService

@ClientService(ApiService::class)
abstract class ApiClientService {

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)

    override fun timeout(model: Timeout, cause: Throwable?): Throwable =
        kotlin.Exception(model.message, cause)

    override fun sqLiteException(model: SQLiteException, cause: Throwable?): Throwable =
        kotlin.Exception(model.message, cause)
}
