package shuttle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.asReference
import shuttle.client.invocable.await
import shuttle.client.service.dsl.IllegalStateException
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@ProgramInput
class Limit(val value: Int)

@ProgramOutput
class Stats(val sum: Int, val label: String)

@ProgramInput
class Shelf(val boxes: Flow<Box>)

@ProgramInput
class Box(val label: String, val sizes: Flow<Int>)

class InterpreterTest {

    @Test
    fun loop() = interpret { client ->
        val stats by client.programs.creating(Limit, Stats) { limit ->
            var sum by 0

            For(limit.value DownTo Literal(1)) { _, value ->
                sum += value
            }

            val label by When {
                (sum GreaterThan Literal(50)) { Literal("large") }
            }.Else {
                Literal("small")
            }

            Return(Stats(sum, label))
        }

        val result = stats(Limit(10)).await()
        assertEquals(55, result.sum)
        assertEquals("large", result.label)
    }

    @Test
    fun caught() = interpret { client ->
        val caught by client.programs.creating(Limit, Stats) { limit ->
            var label by "none"

            Try<Unit> {
                Throw(IllegalStateException(Literal("boom")))
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.data.message.asReference()
            }.Finally {
                label += Literal(", finally")
            }

            Return(Stats(limit.value, label))
        }

        assertEquals("caught boom, finally", caught(Limit(1)).await().label)
    }

    @Test
    fun uncaught() = interpret { client ->
        val failing by client.programs.creating(Limit, Stats) { limit ->
            If(limit.value GreaterThan Literal(0)) {
                Throw(IllegalStateException(Literal("boom")))
            }

            Return(Stats(limit.value, Literal("unreachable")))
        }

        val failure = assertFailsWith<IllegalStateException> {
            failing(Limit(1)).await()
        }

        assertEquals("boom", failure.message)
    }

    @Test
    fun tasks() = interpret { client ->
        val counted by client.programs.creating(Limit, Stats) { limit ->
            var counter by 0
            val mutex by Mutex()

            val first by Launch {
                For(limit.value DownTo Literal(1)) { _, _ ->
                    mutex.WithLock { counter += Literal(1) }
                }
            }

            val second by Launch {
                For(limit.value DownTo Literal(1)) { _, _ ->
                    mutex.WithLock { counter += Literal(1) }
                }
            }

            // Return gives the value early, the last expression otherwise.
            val answer by Async {
                If(Literal(true)) { Return(Literal(40) + Literal(2)) }
                Literal(0)
            }

            first.Join()
            second.Join()

            Return(Stats(counter, answer.Await().ToString()))
        }

        val result = counted(Limit(100)).await()
        assertEquals(200, result.sum)
        assertEquals("42", result.label)
    }

    @Test
    fun nestedFlows() = interpret { client ->
        val packed by client.programs.creating(Shelf, Stats) { shelf ->
            var sum by 0
            var labels by ""

            For(shelf.boxes) { _, box ->
                labels += box.label

                For(box.sizes) { _, size ->
                    sum += size
                }
            }

            Return(Stats(sum, labels))
        }

        val shelf = Shelf(flowOf(Box("a", flowOf(1, 2)), Box("b", flowOf(3))))
        val result = packed(shelf).await()

        assertEquals(6, result.sum)
        assertEquals("ab", result.label)
    }

    @Test
    fun abort() = interpret { client ->
        val aborting by client.programs.creating(Limit, Stats) { limit ->
            Abort(limit.value)
        }

        val failure = assertFailsWith<IllegalStateException> {
            aborting(Limit(3)).await()
        }

        assertTrue(failure.message.orEmpty().endsWith("exit code 3"), failure.message)
    }

    private fun interpret(block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(RoundTripServerEnvironment(), transport)
            val client = ShuttleClient(RoundTripClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
