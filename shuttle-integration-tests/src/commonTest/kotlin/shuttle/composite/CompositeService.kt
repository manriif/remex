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
import shuttle.annotation.FunctionOutput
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

// Composites sit in collections and maps, as their transfers.
@FunctionInput
class Waits(val timeouts: List<Duration>, val statuses: Map<Status, Duration?>)

@FunctionOutput
class Timeline(val sorted: List<Duration>, val statuses: Set<Status>)

@Service(
    id = "test.CompositeService",
    functions = [
        Function("status", Int::class, Status::class),
        Function("waitFor", Wait::class, Duration::class),
        Function("doubled", Duration::class, Duration::class),
        Function("timeline", Waits::class, Timeline::class)
    ],
    extensions = [Function("label", Status::class, String::class)],
    composites = [Composite(Status::class, StatusMapper::class)]
)
interface CompositeService

@ProgramInput
class Request(val timeout: Duration, val status: Status)

// Unsigned numbers are core composites, their operators run on the server.
@ProgramInput
class Unsigned(val small: UByte, val count: UInt, val big: ULong, val values: List<UInt>)

@ProgramOutput
class UnsignedResult(
    val sum: UInt,
    val wrapped: UInt,
    val less: Boolean,
    val quotient: ULong,
    val text: String,
    val values: List<UInt>,
    val fromInt: UInt,
    val widened: UInt,
    val shifted: UInt,
    val masked: UByte
)

@ProgramInput
class Schedule(val timeouts: List<Duration>, val statuses: Set<Status>)

@ProgramOutput
class Scheduled(val timeouts: List<Duration>, val busy: Boolean, val first: Duration)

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

    override fun timeline(timeouts: List<Duration>, statuses: Map<Status, Duration?>): Timeline =
        Timeline(timeouts.sorted(), statuses.keys)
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
