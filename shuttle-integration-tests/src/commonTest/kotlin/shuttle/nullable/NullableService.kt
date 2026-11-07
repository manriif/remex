package shuttle.nullable

import kotlin.time.Duration
import kotlin.time.Instant
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.Inline
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.OptionalReference

// A nullable model holding a nullable leaf, a nested nullable model and a composite.
@FunctionInput
class Limit(val value: Int)

@FunctionInput
class Range(val start: Int, val end: Int?, val limit: Limit?, val timeout: Duration)

@FunctionInput
class Query(val name: String, val range: Range?, val deadline: Instant?)

@FunctionOutput
class Window(val start: Int, val end: Int?)

@FunctionOutput
class Found(val name: String, val window: Window?, val deadline: Instant?)

// Defaulted nullable fields. A program may give them as null or leave them out.
@FunctionInput
class Page(
    val text: String,
    val number: Int? = text.length,
    val limit: Limit? = Limit(number ?: 0),
    val deadline: Instant? = Instant.fromEpochSeconds(1)
)

// The input of an inline function with a nullable builtin.
class Maybe(val value: Int?)

@Service(
    id = "test.NullableService",
    functions = [
        Function("find", Query::class, Found::class),
        Function("paged", Page::class, String::class)
    ],
    inlines = [
        Inline("orZero", Maybe::class, Int::class)
    ]
)
interface NullableService

@ProgramInput
class Bounds(val low: Int, val high: Int?)

@ProgramInput
class Request(val name: String, val bounds: Bounds?, val timeout: Duration?)

@ProgramOutput
class Span(val low: Int, val high: Int?)

@ProgramOutput
class Answer(val missing: Boolean, val span: Span?, val timeout: Duration?)

@ProgramOutput
class Pages(val left: String, val given: String, val number: String, val earlier: String)

@ProgramOutput
class Compared(val text: String, val given: Boolean, val left: Boolean)

// A nullable model holding a nullable model and a composite.
@ProgramOutput
class Depth(val value: Int)

@ProgramOutput
class Level(val depth: Depth?, val timeout: Duration)

@ProgramOutput
class Levels(val level: Level?)

// A program transfer holding a nullable composite, flowing inside a program.
@ProgramTransfer
class Timed(val name: String, val timeout: Duration?)

@ProgramOutput
class Timings(val total: Duration, val missing: Int)

@ProgramOutput
class Checks(
    val bare: Boolean,
    val absent: Boolean,
    val typed: Boolean,
    val fallback: Duration,
    val zero: Int,
    val three: Int,
    val typedZero: Int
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
abstract class NullableClientService {

    context(provider: Provider)
    override fun <R> BlockScope<R>.orZero(value: OptionalReference<IntReference>): IntReference =
        value.OrElse(Literal(0))
}

@ClientEnvironment(NullableClientService::class)
interface NullableClientEnvironment
