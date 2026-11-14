package shuttle.composite

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.invocable.await
import shuttle.client.stdlib.dsl.FromEpochSeconds
import shuttle.client.stdlib.dsl.Literal
import shuttle.client.stdlib.dsl.plus
import shuttle.client.stdlib.dsl.minus
import shuttle.client.stdlib.dsl.div
import shuttle.client.stdlib.dsl.ToUInt
import shuttle.client.stdlib.dsl.Shr
import shuttle.client.stdlib.dsl.LessThan
import shuttle.client.stdlib.dsl.And
import shuttle.client.stdlib.dsl.Parse
import shuttle.client.stdlib.dsl.Seconds
import shuttle.client.stdlib.dsl.ToDuration
import shuttle.composite.dsl.Contains
import shuttle.composite.dsl.Cycle
import shuttle.composite.dsl.Spans
import shuttle.composite.dsl.Describe
import shuttle.composite.dsl.Doubled
import shuttle.composite.dsl.OfMinutes
import shuttle.composite.dsl.Repeated
import shuttle.composite.dsl.plus
import shuttle.composite.dsl.Label
import shuttle.composite.dsl.Literal
import shuttle.composite.dsl.Null
import shuttle.composite.dsl.Status
import shuttle.composite.dsl.When
import shuttle.client.stdlib.dsl.When
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import shuttle.client.stdlib.dsl.Count
import shuttle.client.stdlib.dsl.First
import shuttle.client.stdlib.dsl.Reversed
import shuttle.client.stdlib.dsl.Contains

class CompositeTest {

    // Composites cross as their transfer, both sides hold them as themselves.
    // A when on a composite takes its Kotlin values, a Duration of the core service too.
    @Test
    fun subjectWhen() = composite { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val status by Status(value)
            val doubled by Doubled(Literal(5.seconds))

            val statusLabel by When(status) {
                Equals(Status.Ok) { Literal("ok") }
                Equals(Status.Error, Status.Busy) { Literal("failing") }
            }.Else {
                Literal("other")
            }

            val timeoutLabel by When(doubled) {
                Equals(10.seconds) { Literal("ten") }
            }.Else {
                Literal("other")
            }

            Return(statusLabel + Literal(" ") + timeoutLabel)
        }

        assertEquals("ok ten", labels(0))
        assertEquals("failing ten", labels(5))
    }

    @Test
    fun directCalls() = composite { client ->
        assertEquals(Status.Busy, client.status(5))
        assertEquals("Error", client.label(Status.Error))
        assertEquals(3.seconds, client.doubled(1500.milliseconds))
        assertEquals(6.seconds, client.waitFor(3.seconds, Status.Busy))
    }

    // A direct flow call runs one invocation per collection, stopped when collection stops.
    @Test
    fun directFlow() = composite { client ->
        val repeated = client.repeated(Status.Busy, 3)

        assertEquals(listOf("Busy", "Busy", "Busy"), repeated.toList())
        assertEquals(listOf("Busy", "Busy", "Busy"), repeated.toList())
        assertEquals("Busy", repeated.first())
    }

    // A flow function emits composites, nullable ones included, directly and in programs.
    @Test
    fun compositeFlows() = composite { client ->
        assertEquals(listOf(Status.Busy, Status.Ok), client.cycle(Status.Busy, 2).toList())
        assertEquals(listOf(null, 1.seconds), client.spans(2).toList())

        val counted by client.programs.creating(Int.adapter, Int.adapter) { count ->
            Spans(count).Count() + Literal(Status.Ok).Cycle(count).Count()
        }

        assertEquals(6, counted(3))
    }

    // A failing collector fails its collection with its own exception, like a Kotlin flow.
    @Test
    fun directFlowFailure() = composite { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.repeated(Status.Ok, 3).collect { error("stop at $it") }
        }

        assertEquals("stop at Ok", failure.message)
        assertEquals(Status.Busy, client.status(5))
    }

    // A model transfer keeps every leaf, nanoseconds included.
    @Test
    fun lossless() = composite { client ->
        val duration = 2.seconds + 7.nanoseconds
        assertEquals(duration * 2, client.doubled(duration))
    }

    // Programs read composites from their input, call their functions and export them.
    @Test
    fun program() = composite { client ->
        val respond by client.programs.creating(Request, Response) { request ->
            Return(Response(request.status.Label(), Doubled(request.timeout), Status(Literal(1))))
        }

        val response = respond(Request(4.seconds, Status.Busy))

        assertEquals("Busy", response.label)
        assertEquals(8.seconds, response.timeout)
        assertEquals(Status.Error, response.status)
    }

    // Composites are elements of collections and keys of maps, in functions and programs.
    @Test
    fun collections() = composite { client ->
        val timeline = client.timeline(
            timeouts = listOf(3.seconds, 1.seconds),
            statuses = mapOf(Status.Busy to null)
        )

        assertEquals(listOf(1.seconds, 3.seconds), timeline.sorted)
        assertEquals(setOf(Status.Busy), timeline.statuses)

        val scheduled by client.programs.creating(Schedule, Scheduled) { schedule ->
            Return(
                Scheduled(
                    timeouts = schedule.timeouts.Reversed(),
                    busy = schedule.statuses Contains Literal(Status.Busy),
                    first = schedule.timeouts.First()
                )
            )
        }

        val result = scheduled(
            Schedule(listOf(2.seconds, 5.seconds), setOf(Status.Ok, Status.Busy))
        )

        assertEquals(listOf(5.seconds, 2.seconds), result.timeouts)
        assertEquals(true, result.busy)
        assertEquals(2.seconds, result.first)
    }

    // Unsigned arithmetic, comparison and text follow Kotlin.
    @Test
    fun unsigned() = composite { client ->
        val computed by client.programs.creating(Unsigned, UnsignedResult) { input ->
            Return(
                UnsignedResult(
                    sum = input.count + Literal(5u),
                    wrapped = Literal(0u) - Literal(1u),
                    less = input.count LessThan Literal(4_000_000_000u),
                    quotient = input.big / Literal(3uL),
                    text = input.big.ToString(),
                    values = input.values,
                    fromInt = Literal(7).ToUInt(),
                    widened = input.small + input.small,
                    shifted = input.count.Shr(Literal(1)),
                    masked = input.small.And(Literal(15.toUByte()))
                )
            )
        }

        val input = Unsigned(
            small = 250.toUByte(),
            count = 3_000_000_000u,
            big = 18_000_000_000_000_000_000uL,
            values = listOf(1u, UInt.MAX_VALUE)
        )

        val result = computed(input)

        assertEquals(3_000_000_005u, result.sum)
        assertEquals(UInt.MAX_VALUE, result.wrapped)
        assertEquals(true, result.less)
        assertEquals(6_000_000_000_000_000_000uL, result.quotient)
        assertEquals("18000000000000000000", result.text)
        assertEquals(listOf(1u, UInt.MAX_VALUE), result.values)
        assertEquals(7u, result.fromInt)
        assertEquals(500u, result.widened)
        assertEquals(1_500_000_000u, result.shifted)
        assertEquals(10.toUByte(), result.masked)
    }

    // Literals and equality, on a builtin transfer and on a model transfer.
    @Test
    fun literals() = composite { client ->
        val compare by client.programs.creating(Request, Response) { request ->
            var label by "other"
            val busy = request.status Equals Literal(Status.Busy)
            val long = request.timeout NotEquals Literal(1.seconds)

            If(busy And long) {
                label = Literal("busy and long")
            }

            Return(Response(label, Literal(2.seconds + 5.nanoseconds), Literal(Status.Ok)))
        }

        val response = compare(Request(3.seconds, Status.Busy))

        assertEquals("busy and long", response.label)
        assertEquals(2.seconds + 5.nanoseconds, response.timeout)
        assertEquals(Status.Ok, response.status)
    }

    // Factories on companions and extensions on numbers, like their Kotlin counterparts.
    @Test
    fun creators() = composite { client ->
        val create by client.programs.creating(Request, Created) { _ ->
            Return(
                Created(
                    duration = Literal(5).Seconds,
                    scaled = Literal(2.5).ToDuration(Literal(DurationUnit.HOURS)),
                    instant = Instant.FromEpochSeconds(Literal(10L), Literal(5)),
                    uuid = Uuid.Parse(Literal(UUID_TEXT))
                )
            )
        }

        val created = create(Request(1.seconds, Status.Ok))

        assertEquals(5.seconds, created.duration)
        assertEquals(2.5.hours, created.scaled)
        assertEquals(Instant.fromEpochSeconds(10, 5), created.instant)
        assertEquals(Uuid.parse(UUID_TEXT), created.uuid)
    }

    // A composite without a companion has a typed null named by its class.
    @Test
    fun typedNull() = composite { client ->
        val described by client.programs.creating(Request, Response) { request ->
            val status = Null(Status::class)
            Return(Response(status.ToString(), request.timeout, status.OrElse(request.status)))
        }

        val response = described(Request(1.seconds, Status.Busy))

        assertEquals("null", response.label)
        assertEquals(Status.Busy, response.status)
    }

    // Functions of the service body: a factory on the companion, operators and a flow.
    @Test
    fun declaredFunctions() = composite { client ->
        val respond by client.programs.creating(Request, Response) { request ->
            val status by Status(Literal(1)) + request.status
            var label by ""

            For(status.Repeated(Literal(2))) { _, part -> label += part }

            If(request.status Contains status) {
                label += Literal("!")
            }

            Return(Response(label, Duration.OfMinutes(Literal(2)), status))
        }

        val busy = respond(Request(4.seconds, Status.Busy))

        assertEquals("BusyBusy!", busy.label)
        assertEquals(2.minutes, busy.timeout)
        assertEquals(Status.Busy, busy.status)

        val ok = respond(Request(4.seconds, Status.Ok))

        assertEquals("ErrorError", ok.label)
        assertEquals(Status.Error, ok.status)
    }

    // A left out default is computed by the side calling: the server for a program, the client
    // for a direct call.
    @Test
    fun defaults() = composite { client ->
        val described by client.programs.creating(Request, Response) { request ->
            val label by request.status.Describe() + "/" + request.status.Describe(Literal("s"))
            Return(Response(label, request.timeout, request.status))
        }

        assertEquals("Busy x4/s x1", described(Request(1.seconds, Status.Busy)).label)
        assertEquals("Ok x2", client.describe(Status.Ok))
        assertEquals("a x5", client.describe(Status.Ok, "a", 5))
    }

    private fun composite(block: suspend (ShuttleClient<CompositeClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(CompositeServerEnvironment(), transport)
            val client = ShuttleClient(CompositeClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}

private const val UUID_TEXT = "550e8400-e29b-41d4-a716-446655440000"
