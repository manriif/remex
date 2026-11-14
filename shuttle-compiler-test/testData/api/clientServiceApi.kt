// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Fault
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Service
import shuttle.stdlib.Exception
import shuttle.stdlib.IllegalStateException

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

// Only a receiver, like Clock.System.
object Dice

@Service(
    id = "test.ApiService",
    faults = [Failure::class, Timeout::class, SQLiteException::class],
    composites = [Composite(Level::class, LevelMapper::class)]
)
interface ApiService {

    fun ping()

    fun twice(value: Int): Int

    suspend fun search(text: String, limit: Int?): Page

    fun Int.size(end: Int): Int

    fun Int.scaled(factor: Int): Level

    fun Dice.roll(): Int

    val Int.level: Level

    fun Level.Companion.of(value: Int): Level
}

@ClientService(ApiService::class)
class ApiClientService {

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
