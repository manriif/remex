/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("unused")

package remex.tests.lambda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import remex.annotation.Blocking
import remex.annotation.ClientCallback
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A row the server lends to each call of a lambda, like a database cursor.
interface Row {

    fun index(): Int

    var weight: Int
}

// A result a lambda gives back.
@Model
class Step(val value: Int)

// A sealed result a lambda gives back, like a token of a parser.
@Model
sealed interface Token {

    @Model
    class Word(val text: String) : Token

    @Model
    data object End : Token
}

enum class Priority { Low, High }

// A model without fields, like a marker a lambda gives back.
@Model
data object Skip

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

    // The label of each number below the count, "none" where the lambda gives null.
    fun labels(count: Int, label: (Int) -> String?): List<String>

    // The numbers that the lambda expands each number below the count into.
    fun expand(count: Int, expansion: (Int) -> List<Int>): List<Int>

    // The sum of the steps the lambda gives, a missing one counting zero.
    fun steps(count: Int, step: (Int) -> Step?): Int

    // The pair the lambda gives for each number below the count, "none" where it gives null.
    fun pairs(count: Int, pair: (Int) -> Pair<Int?, Step>?): List<String>

    fun triples(count: Int, triple: (Int) -> Triple<String, List<Int>?, Priority?>): List<String>

    // The entries the lambda gives for each number below the count, "none" where it gives null.
    fun entries(count: Int, entries: (Int) -> Map<String, Int>?): List<String>

    // The indexes of the rows the lambda gives back, like filter.
    fun keep(count: Int, row: (Row) -> Row?): List<Int>

    fun tokens(count: Int, token: (Int) -> Token?): List<String>

    // Whether the lambda gives the marker for each number below the count.
    fun skips(count: Int, skip: (Int) -> Skip?): List<Boolean>

    // The message of a failure of the action, which the server catches, or none.
    fun attempt(action: () -> Unit): String

    // Runs the action in a block whose finally the server counts.
    fun guarded(action: () -> Unit)

    // Keeps the action, which a later call runs.
    fun store(action: () -> Int)

    fun runStored(): Int

    // Runs the kept action once it resumed.
    suspend fun runStoredLater(): Int

    // Calls the action with each number below the count, from a function that blocks its thread.
    fun eachBlocking(count: Int, action: (Int) -> Unit)

    // Calls the action with each number below the count, once it resumed, each time.
    suspend fun eachLater(count: Int, action: (Int) -> Unit)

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

    // A callback deciding with an enum and a duration, like a retry policy the client sets.
    suspend fun retry(
        attempts: Int,
        @ClientCallback decide: suspend (Priority, Duration?) -> Priority?
    ): String

    // A callback the client may leave out, like an optional progress listener. Negative when it
    // does.
    suspend fun countDown(count: Int, @ClientCallback report: (suspend (Int) -> Unit)? = null): Int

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

@Model
class Pick(val label: String, val score: Int)

// A request a program gets from the client with the callback it passes on.
@Model
class Ask(val name: String, val ask: suspend (String) -> Boolean)

@Model
class Watcher(val watcher: suspend (Int) -> Unit)

// A countdown a program gets from the client, its listener optional.
@Model
class Countdown(val count: Int, val report: (suspend (Int) -> Unit)? = null)

// A policy a program gets from the client with the callback it passes on.
@Model
class Policy(val attempts: Int, val decide: suspend (Priority, Duration?) -> Priority?)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class CursorRow(val index: Int) {

    var weight = 0
}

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

    override fun weight(receiver: CursorRow): Int = receiver.weight

    override fun weight(receiver: CursorRow, value: Int) {
        receiver.weight = value
    }

    override fun visit(count: Int, action: CursorRow.(Int) -> Unit) {
        repeat(count) { CursorRow(it).action(it * 10) }
    }

    override fun accumulate(numbers: List<Int>, operation: (Int, Int) -> Step): Int =
        numbers.fold(0) { total, number ->
            operation(total, number).value
        }

    override fun labels(count: Int, label: (Int) -> String?): List<String> =
        List(count) { label(it) ?: "none" }

    override fun expand(count: Int, expansion: (Int) -> List<Int>): List<Int> =
        List(count) { it }.flatMap(expansion)

    override fun steps(count: Int, step: (Int) -> Step?): Int =
        List(count) { step(it)?.value ?: 0 }.sum()

    override fun pairs(count: Int, pair: (Int) -> Pair<Int?, Step>?): List<String> =
        List(count) { number ->
            pair(number)?.let { [first, step] -> "$first:${step.value}" } ?: "none"
        }

    override fun triples(
        count: Int,
        triple: (Int) -> Triple<String, List<Int>?, Priority?>
    ): List<String> = List(count) { number ->
        val [label, numbers, priority] = triple(number)
        "$label/$numbers/$priority"
    }

    override fun entries(count: Int, entries: (Int) -> Map<String, Int>?): List<String> =
        List(count) { entries(it)?.entries?.joinToString() ?: "none" }

    // The same row comes back, the one the server lent.
    override fun keep(count: Int, row: (CursorRow) -> CursorRow?): List<Int> =
        List(count) { CursorRow(it) }.mapNotNull { cursor ->
            row(cursor)?.takeIf { it === cursor }?.index
        }

    override fun tokens(count: Int, token: (Int) -> Token?): List<String> = List(count) {
        when (val given = token(it)) {
            is Token.Word -> "word ${given.text}"
            Token.End -> "end"
            null -> "none"
        }
    }

    override fun skips(count: Int, skip: (Int) -> Skip?): List<Boolean> =
        List(count) { skip(it) == Skip }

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

    @Blocking
    override fun eachBlocking(count: Int, action: (Int) -> Unit) = repeat(count, action)

    override suspend fun eachLater(count: Int, action: (Int) -> Unit) {
        repeat(count) {
            yield()
            action(it)
        }
    }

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
        repeat(steps) { index -> report(index + 1, steps.takeIf { it > 1 }) }
        return steps
    }

    override suspend fun choose(
        first: Pick,
        second: Pick?,
        prefer: suspend (Pick, Pick?) -> Pick?
    ): String = prefer(first, second)?.let { "${it.label} ${it.score}" } ?: "none"

    // Low then High in turn, after no delay first.
    override suspend fun retry(
        attempts: Int,
        decide: suspend (Priority, Duration?) -> Priority?
    ): String = List(attempts) { attempt ->
        val priority = if (attempt % 2 == 0) Priority.Low else Priority.High
        val delay = if (attempt == 0) null else attempt.seconds

        decide(priority, delay)?.name ?: "none"
    }.joinToString()

    override suspend fun countDown(count: Int, report: (suspend (Int) -> Unit)?): Int {
        (count downTo 1).forEach { report?.invoke(it) }
        return if (report == null) -count else count
    }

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
