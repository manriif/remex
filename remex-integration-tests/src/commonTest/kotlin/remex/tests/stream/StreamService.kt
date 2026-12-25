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

package remex.tests.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalArgumentException

@Model
class Tick(val index: Int, val label: String?)

@Model
class Chunk(val label: String, val values: Flow<Int>, val extra: Flow<Int>?)

// An element holding a flow of its own model, like a tree read lazily.
@Model
class Branch(val value: Int, val branches: Flow<Branch>)

@Fault
class ElementRejected(val element: Int) : IllegalArgumentException("Rejected $element")

@Service(
    id = "test.StreamService",
    faults = [ElementRejected::class]
)
interface StreamService {

    suspend fun sum(values: Flow<Int>): Int

    suspend fun sumFirstTwo(values: Flow<Int>): Int

    suspend fun countTo(count: Int, sink: FlowCollector<Int>)

    // Flow functions emitting models, nullable values and collections.
    fun ticks(count: Int): Flow<Tick>

    fun gaps(count: Int): Flow<Int?>

    fun batches(count: Int): Flow<List<Int>>

    // The elements of an input flow hold flows.
    suspend fun chunkTotals(chunks: Flow<Chunk>): List<String>

    suspend fun lateTotal(chunks: Flow<Chunk>): Int

    suspend fun weight(branches: Flow<Branch>): Int

    suspend fun sumOrRejected(values: Flow<Int>): Int

    suspend fun sumOnDefault(values: Flow<Int>): Int
}

@Model
class Batch(val values: Flow<Int>)

@Model
class Totals(val input: Int, val produced: Int, val counted: Int)

@Model
class Sink(val sink: FlowCollector<Int>)

@Model
class Rejections(val count: Int, val last: Int)

@Model
class Counts(
    val count: Int,
    val counted: Flow<Int>,
    val shifted: Flow<Int>?,
    val steps: Flow<Step>
)

@Model
class Step(val index: Int, val label: String)

@Model
class Rounds(val rounds: List<Counts>)

// The exception both sides know, matched and rebuilt once for the client and the server.
class ElementRejectedException(val element: Int) : kotlin.IllegalArgumentException("$element")

interface StreamFaults : StreamService.Faults {

    override fun elementRejected(throwable: Throwable): ElementRejected? =
        (throwable as? ElementRejectedException)?.let { ElementRejected(it.element) }

    override fun elementRejected(model: ElementRejected, cause: Throwable?): Throwable =
        ElementRejectedException(model.element)
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(StreamService::class)
class StreamServerService : StreamFaults {

    // Completed once countTo emitted everything, which a test waits for inside its collector.
    val counted = CompletableDeferred<Unit>()

    override suspend fun sum(values: Flow<Int>): Int =
        values.fold(0) { total, value ->
            total + value
        }

    // Stops after two elements, which closes the collection.
    override suspend fun sumFirstTwo(values: Flow<Int>): Int =
        values.take(2).fold(0) { total, value ->
            total + value
        }

    override suspend fun countTo(count: Int, sink: FlowCollector<Int>) {
        repeat(count) { sink.emit(it) }
        val _ = counted.complete(Unit)
    }

    override fun ticks(count: Int): Flow<Tick> = flow {
        repeat(count) { emit(Tick(it, if (it % 2 == 0) "even" else null)) }
    }

    override fun gaps(count: Int): Flow<Int?> = flow {
        repeat(count) { emit(it.takeIf { it % 2 == 0 }) }
    }

    override fun batches(count: Int): Flow<List<Int>> = flow {
        repeat(count) { emit(List(it) { index -> index }) }
    }

    override suspend fun chunkTotals(chunks: Flow<Chunk>): List<String> = chunks.map { chunk ->
        val extra = chunk.extra?.let { sum(it) }
        "${chunk.label}=${sum(chunk.values)}" + extra?.let { "+$it" }.orEmpty()
    }.toList()

    // Reads a flow of an element after moving past it.
    override suspend fun lateTotal(chunks: Flow<Chunk>): Int = sum(chunks.toList().first().values)

    override suspend fun weight(branches: Flow<Branch>): Int = branches.fold(0) { total, branch ->
        total + branch.value + weight(branch.branches)
    }

    // A rejected element gives its negation, caught as the exception the server rebuilds.
    override suspend fun sumOrRejected(values: Flow<Int>): Int = try {
        sum(values)
    } catch (exception: ElementRejectedException) {
        -exception.element
    }

    // Collects on another dispatcher, where a failure crosses a coroutine boundary.
    override suspend fun sumOnDefault(values: Flow<Int>): Int =
        withContext(Dispatchers.Default) { sum(values) }
}

@ServerEnvironment(StreamServerService::class)
interface StreamServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(StreamService::class)
class StreamClientService : StreamFaults

@ClientEnvironment(StreamClientService::class)
interface StreamClientEnvironment
