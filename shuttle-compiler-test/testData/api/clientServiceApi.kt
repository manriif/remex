// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Property
import shuttle.annotation.Service
import shuttle.fault.Exception
import shuttle.fault.IllegalStateException

@FunctionInput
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

// A composite created by a factory on its companion, and on Int like Kotlin's 5.seconds.
class Level(val value: Int) {

    companion object
}

object LevelMapper : Mapper<Level, Int> {

    override fun map(value: Level): Int = value.value

    override fun unmap(transfer: Int): Level = Level(transfer)
}

@FunctionInput
class Scale(val value: Int, val factor: Int)

// Only a receiver, like Clock.System.
object Dice

@Service(
    id = "test.ApiService",
    functions = [
        Function("ping", Unit::class, Unit::class),
        Function("twice", Int::class, Int::class),
        Function("search", Query::class, Page::class, suspend = true)
    ],
    extensions = [
        Function("size", Range::class, Int::class),
        Function("scaled", Scale::class, Level::class),
        Function("roll", Dice::class, Int::class)
    ],
    properties = [Property("level", Int::class, Level::class)],
    composites = [
        Composite(
            Level::class,
            LevelMapper::class,
            factories = [Function("of", Int::class, Level::class)]
        )
    ],
    faults = [Failure::class, Timeout::class, SQLiteException::class]
)
interface ApiService

@ClientService(ApiService::class)
abstract class ApiClientService {

    override fun failure(throwable: Throwable): Failure? = null

    override fun timeout(throwable: Throwable): Timeout? = null

    override fun sqLiteException(throwable: Throwable): SQLiteException? = null

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)

    override fun timeout(model: Timeout, cause: Throwable?): Throwable =
        kotlin.Exception(model.message, cause)

    override fun sqLiteException(model: SQLiteException, cause: Throwable?): Throwable =
        kotlin.Exception(model.message, cause)
}
