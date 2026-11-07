package shuttle.composite

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.asReference
import shuttle.client.invocable.await
import shuttle.client.service.dsl.FromEpochSeconds
import shuttle.client.service.dsl.Literal
import shuttle.client.service.dsl.Parse
import shuttle.client.service.dsl.Seconds
import shuttle.client.service.dsl.ToDuration
import shuttle.composite.dsl.Doubled
import shuttle.composite.dsl.Label
import shuttle.composite.dsl.Literal
import shuttle.composite.dsl.Null
import shuttle.composite.dsl.Status
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

class CompositeTest {

    // Composites cross as their transfer, both sides hold them as themselves.
    @Test
    fun directCalls() = composite { client ->
        assertEquals(Status.Busy, client.status(5).await())
        assertEquals("Error", client.label(Status.Error).await())
        assertEquals(3.seconds, client.doubled(1500.milliseconds).await())
        assertEquals(6.seconds, client.waitFor(Wait(3.seconds, Status.Busy)).await())
    }

    // A model transfer keeps every leaf, nanoseconds included.
    @Test
    fun lossless() = composite { client ->
        val duration = 2.seconds + 7.nanoseconds
        assertEquals(duration * 2, client.doubled(duration).await())
    }

    // Programs read composites from their input, call their functions and export them.
    @Test
    fun program() = composite { client ->
        val respond by client.programs.creating(Request, Response) { request ->
            Return(Response(request.status.Label(), Doubled(request.timeout), Status(Literal(1))))
        }

        val response = respond(Request(4.seconds, Status.Busy)).await()

        assertEquals("Busy", response.label)
        assertEquals(8.seconds, response.timeout)
        assertEquals(Status.Error, response.status)
    }

    // Literals and equality, on a builtin transfer and on a model transfer.
    @Test
    fun literals() = composite { client ->
        val compare by client.programs.creating(Request, Response) { request ->
            var label by "other"
            val busy = request.status.asReference() Equals Literal(Status.Busy)
            val long = request.timeout.asReference() NotEquals Literal(1.seconds)

            If(busy And long) {
                label = Literal("busy and long")
            }

            Return(Response(label, Literal(2.seconds + 5.nanoseconds), Literal(Status.Ok)))
        }

        val response = compare(Request(3.seconds, Status.Busy)).await()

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

        val created = create(Request(1.seconds, Status.Ok)).await()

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

        val response = described(Request(1.seconds, Status.Busy)).await()

        assertEquals("null", response.label)
        assertEquals(Status.Busy, response.status)
    }

    private fun composite(block: suspend (ShuttleClient<CompositeClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(CompositeServerEnvironment(), transport)
            val client = ShuttleClient(CompositeClientEnvironment, transport)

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
