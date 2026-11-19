package shuttle.tests.composite

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import shuttle.adapter.Mapper
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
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

@FunctionOutput
class Timeline(val sorted: List<Duration>, val statuses: Set<Status>)

@Service(
    id = "test.CompositeService",
    composites = [Composite(Status::class, StatusMapper::class)]
)
interface CompositeService {

    fun status(value: Int): Status

    fun waitFor(timeout: Duration, status: Status): Duration

    fun doubled(value: Duration): Duration

    fun timeline(timeouts: List<Duration>, statuses: Map<Status, Duration?>): Timeline

    fun Status.label(): String

    // A factory called on the companion, operators and a flow, declared in the service body.
    fun Duration.Companion.ofMinutes(count: Int): Duration

    operator fun Status.plus(other: Status): Status

    operator fun Status.contains(other: Status): Boolean

    // The other Kotlin operators: increments, ranges and invoke.
    operator fun Status.inc(): Status

    operator fun Status.dec(): Status

    operator fun Status.rangeTo(other: Status): List<Status>

    operator fun Status.rangeUntil(other: Status): List<Status>

    operator fun Status.invoke(times: Int): String

    fun Status.repeated(times: Int): Flow<String>

    // Flows of composites.
    fun Status.cycle(times: Int): Flow<Status>

    fun spans(count: Int): Flow<Duration?>

    // Defaults reading the receiver and an earlier parameter.
    fun Status.describe(prefix: String = name, times: Int = prefix.length): String
}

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

enum class Priority { Low, Normal, High }

// A track ordered by a core composite, a mapped enum, an enum, or a nullable one of them.
@ProgramInput
class Track(
    val name: String,
    val length: Duration,
    val status: Status,
    val priority: Priority,
    val paused: Duration?,
    val previous: Priority?
)

@ProgramInput
class Playlist(val tracks: List<Track>)

@ProgramOutput
class Ordered(
    val sorted: List<Duration>,
    val maximum: Duration,
    val longest: String,
    val shortest: Duration,
    val byStatus: List<String>,
    val byPriority: List<String>,
    val byPause: List<String>,
    val byPrevious: List<String>,
    val label: String,
    val compared: Int,
    val valuesOrder: Int,
    val priorityOrder: Int,
    val busyAfterOk: Boolean
)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CompositeService::class)
class CompositeServerService {

    override fun status(value: Int): Status = Status.entries.first { it.code == value }

    // A busy status waits twice as long.
    override fun waitFor(timeout: Duration, status: Status): Duration =
        if (status == Status.Busy) timeout * 2 else timeout

    override fun label(receiver: Status): String = receiver.name

    override fun doubled(value: Duration): Duration = value * 2

    override fun ofMinutes(receiver: Duration.Companion, count: Int): Duration = count.minutes

    // The status with the higher code.
    override fun plus(receiver: Status, other: Status): Status =
        if (receiver.code >= other.code) receiver else other

    override fun contains(receiver: Status, other: Status): Boolean = receiver.code >= other.code

    // The next status in order, then the first again.
    override fun inc(receiver: Status): Status =
        Status.entries[(receiver.ordinal + 1) % Status.entries.size]

    override fun dec(receiver: Status): Status =
        Status.entries[(receiver.ordinal + Status.entries.size - 1) % Status.entries.size]

    override fun rangeTo(receiver: Status, other: Status): List<Status> =
        Status.entries.subList(receiver.ordinal, other.ordinal + 1)

    override fun rangeUntil(receiver: Status, other: Status): List<Status> =
        Status.entries.subList(receiver.ordinal, other.ordinal)

    override fun invoke(receiver: Status, times: Int): String = receiver.name.repeat(times)

    override fun repeated(receiver: Status, times: Int): Flow<String> =
        List(times) { receiver.name }.asFlow()

    // From the receiver, through every status in order.
    override fun cycle(receiver: Status, times: Int): Flow<Status> = List(times) { index ->
        Status.entries[(receiver.ordinal + index) % Status.entries.size]
    }.asFlow()

    override fun spans(count: Int): Flow<Duration?> =
        List(count) { if (it == 0) null else it.seconds }.asFlow()

    override fun describe(receiver: Status, prefix: String, times: Int): String = "$prefix x$times"

    override fun timeline(timeouts: List<Duration>, statuses: Map<Status, Duration?>): Timeline =
        Timeline(timeouts.sorted(), statuses.keys)
}

@ServerEnvironment(CompositeServerService::class)
interface CompositeServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CompositeService::class)
class CompositeClientService

@ClientEnvironment(CompositeClientService::class)
interface CompositeClientEnvironment
