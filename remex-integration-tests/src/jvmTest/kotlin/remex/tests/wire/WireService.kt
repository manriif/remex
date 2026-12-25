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

package remex.tests.wire

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.fold
import remex.annotation.ClientCallback
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.NoSuchElementException
import kotlin.time.Duration

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// One small declaration per kind of value, for the messages that docs/advanced/wire-format.md
// shows.
@Model
class Point(val x: Int, val y: Int)

@Model
class Shape(val name: String, val origin: Point?, val corners: List<Point>)

@Model
sealed interface Paint {

    @Model
    class Solid(val color: Int) : Paint

    @Model
    class Striped(val colors: List<Int>) : Paint

    @Model
    data object None : Paint
}

enum class Level { Low, High }

@Fault
class ShapeMissing(val name: String) : NoSuchElementException("No shape $name")

class ShapeMissingException(val name: String) : kotlin.NoSuchElementException("No shape $name")

interface Canvas

@Service(id = "wire.Shapes", faults = [ShapeMissing::class], resources = [Canvas::class])
interface WireService {

    fun add(a: Int, b: Int): Int

    fun label(point: Point?): String?

    fun mirror(point: Point?): Point?

    fun outline(shape: Shape): List<Point>

    fun sizes(shapes: Map<String, Int>): Set<Int>

    fun repaint(paint: Paint, level: Level): Paint

    fun stretch(duration: Duration): Duration

    fun <T> twice(value: T): Pair<T, T>

    fun open(name: String): Canvas

    fun Canvas.width(): Int

    fun points(count: Int): Flow<Point>

    suspend fun total(values: Flow<Int>): Int

    suspend fun countTo(count: Int, sink: FlowCollector<Int>)

    suspend fun ask(question: String, @ClientCallback answer: suspend (String) -> Int): Int

    fun find(name: String): Shape
}

interface WireFaults : WireService.Faults {

    override fun shapeMissing(throwable: Throwable): ShapeMissing? =
        (throwable as? ShapeMissingException)?.let { ShapeMissing(it.name) }

    override fun shapeMissing(model: ShapeMissing, cause: Throwable?): Throwable =
        ShapeMissingException(model.name)
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class Board(val name: String) : AutoCloseable {

    override fun close() = Unit
}

@ServerService(
    WireService::class,
    resources = [ResourceBinding(Canvas::class, Board::class)]
)
class WireServerService : WireFaults {

    override fun add(a: Int, b: Int): Int = a + b

    override fun label(point: Point?): String? = point?.let { "${it.x},${it.y}" }

    override fun mirror(point: Point?): Point? = point

    override fun outline(shape: Shape): List<Point> = listOfNotNull(shape.origin) + shape.corners

    override fun sizes(shapes: Map<String, Int>): Set<Int> = shapes.values.toSet()

    override fun repaint(paint: Paint, level: Level): Paint = when (level) {
        Low -> paint
        High -> Paint.Striped(listOf(1, 2))
    }

    override fun stretch(duration: Duration): Duration = duration * 2

    override fun <T> twice(value: T): Pair<T, T> = value to value

    override fun open(name: String): Board = Board(name)

    override fun width(receiver: Board): Int = receiver.name.length

    override fun points(count: Int): Flow<Point> = flow {
        repeat(count) { emit(Point(it + 3, it + 4)) }
    }

    override suspend fun total(values: Flow<Int>): Int =
        values.fold(0) { total, value ->
            total + value
        }

    override suspend fun countTo(count: Int, sink: FlowCollector<Int>) {
        repeat(count) { sink.emit(it) }
    }

    override suspend fun ask(question: String, answer: suspend (String) -> Int): Int =
        answer(question) + 1

    override fun find(name: String): Shape = throw ShapeMissingException(name)
}

@ServerEnvironment(WireServerService::class)
interface WireServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(WireService::class)
class WireClientService : WireFaults

@ClientEnvironment(WireClientService::class)
interface WireClientEnvironment
