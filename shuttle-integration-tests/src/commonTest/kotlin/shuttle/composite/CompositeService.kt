package shuttle.composite

import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.uuid.Uuid
import shuttle.adapter.Mapper
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

// A composite crossing as a builtin.
enum class Status(val code: Int) { Ok(0), Error(1), Busy(5) }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = value.code

    override fun unmap(transfer: Int): Status = Status.entries.first { it.code == transfer }
}

@FunctionInput
class Wait(val timeout: Duration, val status: Status)

@Service(
    id = "test.CompositeService",
    functions = [
        Function("status", Int::class, Status::class),
        Function("waitFor", Wait::class, Duration::class),
        Function("doubled", Duration::class, Duration::class)
    ],
    extensions = [Function("label", Status::class, String::class)],
    composites = [Composite(Status::class, StatusMapper::class)]
)
interface CompositeService

@ProgramInput
class Request(val timeout: Duration, val status: Status)

@ProgramOutput
class Response(val label: String, val timeout: Duration, val status: Status)

// The core composites, created in programs like in Kotlin.
@ProgramOutput
class Created(val duration: Duration, val scaled: Duration, val instant: Instant, val uuid: Uuid)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CompositeService::class)
class CompositeServerService {

    override fun status(value: Int): Status = Status.entries.first { it.code == value }

    // A busy status waits twice as long.
    override fun waitFor(timeout: Duration, status: Status): Duration =
        if (status == Status.Busy) timeout * 2 else timeout

    override fun label(value: Status): String = value.name

    override fun doubled(value: Duration): Duration = value * 2
}

@ServerEnvironment(CompositeServerService::class)
interface CompositeServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CompositeService::class)
abstract class CompositeClientService

@ClientEnvironment(CompositeClientService::class)
interface CompositeClientEnvironment
