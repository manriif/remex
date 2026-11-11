package shuttle.composite

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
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

    override suspend fun repeated(receiver: Status, times: Int, collector: FlowCollector<String>) {
        repeat(times) { collector.emit(receiver.name) }
    }

    // From the receiver, through every status in order.
    override suspend fun cycle(receiver: Status, times: Int, collector: FlowCollector<Status>) {
        repeat(times) { index ->
            collector.emit(Status.entries[(receiver.ordinal + index) % Status.entries.size])
        }
    }

    override suspend fun spans(count: Int, collector: FlowCollector<Duration?>) {
        repeat(count) { collector.emit(if (it == 0) null else it.seconds) }
    }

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
