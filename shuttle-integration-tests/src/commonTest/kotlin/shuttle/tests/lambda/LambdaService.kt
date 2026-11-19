package shuttle.tests.lambda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import shuttle.annotation.ClientCallback
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.HandleBinding
import shuttle.annotation.ProgramInput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A row the server lends to each call of a lambda, like a database cursor.
interface Row {

    fun index(): Int
}

// A result a lambda gives back.
@FunctionInput
class Step(val value: Int)

@Service(id = "test.LambdaService", handles = [Row::class])
interface LambdaService {

    // Calls the action with each number below the count.
    fun each(count: Int, action: (Int) -> Unit)

    // The numbers the predicate keeps, like filter.
    fun List<Int>.retain(predicate: (Int) -> Boolean): List<Int>

    // Calls the action from another dispatcher, between suspensions.
    suspend fun List<Int>.forEachSuspending(action: suspend (Int) -> Unit)

    fun rows(count: Int, action: (Row) -> Unit)

    // A lambda with a receiver, like kapi's scopes.
    fun visit(count: Int, action: Row.(Int) -> Unit)

    // Folds the numbers through a lambda of two values giving a model.
    fun accumulate(numbers: List<Int>, operation: (Int, Int) -> Step): Int

    // The message of a failure of the action, which the server catches, or none.
    fun attempt(action: () -> Unit): String

    // Runs the action in a block whose finally the server counts.
    fun guarded(action: () -> Unit)

    // Keeps the action, which a later call runs.
    fun store(action: () -> Int)

    fun runStored(): Int

    // Runs the kept action once it resumed.
    suspend fun runStoredLater(): Int

    fun twice(value: Int): Int

    fun storeSuspending(action: suspend () -> Int)

    suspend fun pause(): Int

    // Calls the cleanup with the value when the program passes one, like a Ksqlite bind.
    fun bind(value: Int, cleanup: ((Int) -> Unit)? = null): Int

    // Five values, like an authorizer: an action, its details, some nullable.
    fun authorize(check: (Int, String, String?, Boolean, Long) -> Boolean): String

    // Callbacks of the client, which the server calls back while the function runs.
    suspend fun confirm(name: String, @ClientCallback ask: suspend (String) -> Boolean): String

    suspend fun progress(steps: Int, @ClientCallback report: suspend (Int, Int?) -> Unit): Int

    // A callback taking models and giving one, like resolving a conflict with data only the
    // client has.
    suspend fun choose(
        first: Pick,
        second: Pick?,
        @ClientCallback prefer: suspend (Pick, Pick?) -> Pick?
    ): String

    // Listeners kept until removed, like a database update hook.
    fun addListener(listener: (Int) -> Unit)

    fun removeListener(listener: (Int) -> Unit)

    // Calls each listener with the value, then gives how many there are.
    fun publish(value: Int): Int

    // Watchers of the client, kept until removed, like listeners.
    suspend fun watch(@ClientCallback watcher: suspend (Int) -> Unit)

    suspend fun unwatch(@ClientCallback watcher: suspend (Int) -> Unit)

    suspend fun ping(value: Int): Int
}

@FunctionTransfer
class Pick(val label: String, val score: Int)

// A request a program gets from the client with the callback it passes on.
@ProgramInput
class Ask(val name: String, val ask: suspend (String) -> Boolean)

@ProgramInput
class Watcher(val watcher: suspend (Int) -> Unit)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class CursorRow(val index: Int)

@ServerService(LambdaService::class, handles = [HandleBinding(Row::class, CursorRow::class)])
class LambdaServerService {

    var finallies = 0
    var stored: (() -> Int)? = null

    override fun each(count: Int, action: (Int) -> Unit) {
        repeat(count, action)
    }

    override fun retain(receiver: List<Int>, predicate: (Int) -> Boolean): List<Int> =
        receiver.filter(predicate)

    override suspend fun forEachSuspending(receiver: List<Int>, action: suspend (Int) -> Unit) {
        receiver.forEach { number ->
            yield()
            withContext(Dispatchers.Default) { action(number) }
        }
    }

    override fun rows(count: Int, action: (CursorRow) -> Unit) {
        repeat(count) { action(CursorRow(it)) }
    }

    override fun index(receiver: CursorRow): Int = receiver.index

    override fun visit(count: Int, action: CursorRow.(Int) -> Unit) {
        repeat(count) { CursorRow(it).action(it * 10) }
    }

    override fun accumulate(numbers: List<Int>, operation: (Int, Int) -> Step): Int =
        numbers.fold(0) { total, number -> operation(total, number).value }

    override fun attempt(action: () -> Unit): String = try {
        action()
        "none"
    } catch (exception: IllegalStateException) {
        "caught ${exception.message}"
    }

    override fun guarded(action: () -> Unit) {
        try {
            action()
        } finally {
            finallies++
        }
    }

    override fun store(action: () -> Int) {
        stored = action
    }

    override fun runStored(): Int = stored!!()

    override suspend fun runStoredLater(): Int {
        yield()
        return stored!!()
    }

    override fun twice(value: Int): Int = value * 2

    var storedSuspending: (suspend () -> Int)? = null

    override fun storeSuspending(action: suspend () -> Int) {
        storedSuspending = action
    }

    override fun bind(value: Int, cleanup: ((Int) -> Unit)?): Int {
        cleanup?.invoke(value)
        return value
    }

    override fun authorize(check: (Int, String, String?, Boolean, Long) -> Boolean): String {
        val allowed = check(1, "main", null, true, 7L)
        val denied = check(2, "temp", "table", false, 0L)

        return "$allowed $denied"
    }

    override suspend fun pause(): Int {
        yield()
        return 1
    }

    override suspend fun confirm(name: String, ask: suspend (String) -> Boolean): String =
        if (ask(name)) "kept $name" else "dropped $name"

    override suspend fun progress(steps: Int, report: suspend (Int, Int?) -> Unit): Int {
        repeat(steps) { report(it + 1, steps.takeIf { it > 1 }) }
        return steps
    }

    override suspend fun choose(
        first: Pick,
        second: Pick?,
        prefer: suspend (Pick, Pick?) -> Pick?
    ): String = prefer(first, second)?.let { "${it.label} ${it.score}" } ?: "none"

    // A set, so the same listener added twice counts once.
    private val listeners = mutableSetOf<(Int) -> Unit>()

    override fun addListener(listener: (Int) -> Unit) {
        listeners += listener
    }

    override fun removeListener(listener: (Int) -> Unit) {
        listeners -= listener
    }

    override fun publish(value: Int): Int {
        listeners.forEach { it(value) }
        return listeners.size
    }

    private val watchers = mutableSetOf<suspend (Int) -> Unit>()

    override suspend fun watch(watcher: suspend (Int) -> Unit) {
        watchers += watcher
    }

    override suspend fun unwatch(watcher: suspend (Int) -> Unit) {
        watchers -= watcher
    }

    override suspend fun ping(value: Int): Int {
        watchers.forEach { it(value) }
        return watchers.size
    }
}

@ServerEnvironment(LambdaServerService::class)
interface LambdaServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(LambdaService::class)
class LambdaClientService

@ClientEnvironment(LambdaClientService::class)
interface LambdaClientEnvironment
