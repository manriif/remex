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

package remex.tests.nullable

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Defaulted
import remex.annotation.Inline
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.dsl.BlockScope
import remex.client.stdlib.dsl.Abs
import remex.client.stdlib.dsl.Literal
import remex.reference.CompositeReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// A nullable model holding a nullable leaf, a nested nullable model and a composite.
@Model
class Limit(val value: Int)

@Model
class Range(val start: Int, val end: Int?, val limit: Limit?, val timeout: Duration)

@Model
class Query(val name: String, val range: Range?, val deadline: Instant?)

@Model
class Window(val start: Int, val end: Int?)

@Model
class Found(val name: String, val window: Window?, val deadline: Instant?)

// Defaulted nullable fields. A program may give them as null or leave them out.
@Model
@Defaulted
class Page(
    val text: String,
    val number: Int? = text.length,
    val limit: Limit? = Limit(number ?: 0),
    val deadline: Instant? = Instant.fromEpochSeconds(1)
)

@Service(id = "test.NullableService")
interface NullableService {

    fun find(name: String, range: Range?, deadline: Instant?): Found

    fun paged(
        text: String,
        number: Int? = text.length,
        limit: Limit? = Limit(number ?: 0),
        deadline: Instant? = Instant.fromEpochSeconds(1)
    ): String

    // Inline functions: a nullable builtin, a receiver with a lambda, and a type parameter.
    @Inline
    fun orZero(value: Int?): Int

    @Inline
    fun Int?.orCompute(fallback: () -> Int): Int

    @Inline
    fun <T> T?.orFail(): T

    // Inline functions of models and composites, nullable or not.
    @Inline
    fun Bounds.width(): Int

    @Inline
    fun Bounds?.orUnit(): Bounds

    @Inline
    fun Duration?.orSecond(): Duration
}

@Model
class Bounds(val low: Int, val high: Int?)

@Model
class Request(val name: String, val bounds: Bounds?, val timeout: Duration?)

@Model
class Span(val low: Int, val high: Int?)

@Model
class Answer(val missing: Boolean, val span: Span?, val timeout: Duration?)

@Model
class Pages(val left: String, val given: String, val number: String, val earlier: String)

@Model
class Compared(val text: String, val given: Boolean, val left: Boolean)

// A nullable model holding a nullable model and a composite.
@Model
class Depth(val value: Int)

@Model
class Level(val depth: Depth?, val timeout: Duration)

@Model
class Levels(val level: Level?)

// A program transfer holding a nullable composite, flowing inside a program.
@Model
class Timed(val name: String, val timeout: Duration?)

@Model
class Timings(val total: Duration, val missing: Int)

@Model
class Checks(
    val bare: Boolean,
    val absent: Boolean,
    val typed: Boolean,
    val fallback: Duration,
    val zero: Int,
    val three: Int,
    val typedZero: Int,
    val computed: Int,
    val given: Int,
    val generic: Int
)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(NullableService::class)
class NullableServerService {

    // The window ends at the range end, or at the limit, or stays open.
    // The deadline, a nullable composite, comes back as it went.
    override fun find(name: String, range: Range?, deadline: Instant?): Found {
        val window = range?.let {
            val end = it.end ?: it.limit?.value?.plus(it.timeout.inWholeSeconds.toInt())
            Window(it.start, end)
        }

        return Found(name, window, deadline)
    }

    override fun paged(text: String, number: Int?, limit: Limit?, deadline: Instant?): String =
        "$text $number ${limit?.value} ${deadline?.epochSeconds}"
}

@ServerEnvironment(NullableServerService::class)
interface NullableServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(NullableService::class)
// The zero inline functions fall back to, set when the client is created.
class NullableClientService(private val zero: Int = 0) {

    // A stdlib function resolves in an inline function, like the standard library in Kotlin.
    context(provider: Provider)
    override fun <R> BlockScope<R>.orZero(value: OptionalReference<IntReference>): IntReference =
        value.OrElse(Abs(Literal(zero)))

    // The fallback runs only for a null receiver.
    context(provider: Provider)
    override fun <R> BlockScope<R>.orCompute(
        receiver: OptionalReference<IntReference>,
        fallback: BlockScope<R>.() -> IntReference
    ): IntReference {
        var result by receiver.OrElse(Literal(0))
        If(receiver.IsNull()) { result = fallback() }

        return result
    }

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.orFail(receiver: OptionalReference<T>): T =
        receiver.OrThrow()

    // A model is read as its twin.
    context(provider: Provider)
    override fun <R> BlockScope<R>.width(receiver: Bounds.Reference): IntReference =
        receiver.High.OrElse(receiver.Low) - receiver.Low

    context(provider: Provider)
    override fun <R> BlockScope<R>.orUnit(
        receiver: OptionalReference<Bounds.Reference>
    ): Bounds.Reference = receiver.OrElse(Bounds(Literal(0), Optional(Literal(1))))

    context(provider: Provider)
    override fun <R> BlockScope<R>.orSecond(
        receiver: OptionalReference<CompositeReference<Duration, DurationMapper>>
    ): CompositeReference<Duration, DurationMapper> = receiver.OrElse(Literal(1.seconds))
}

@ClientEnvironment(NullableClientService::class)
interface NullableClientEnvironment
