package shuttle.nullable

import kotlin.time.Duration
import kotlin.time.Instant
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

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

@Service(
    id = "test.NullableService",
    functions = [Function("find", Query::class, Found::class)]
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
}

@ServerEnvironment(NullableServerService::class)
interface NullableServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(NullableService::class)
abstract class NullableClientService

@ClientEnvironment(NullableClientService::class)
interface NullableClientEnvironment
