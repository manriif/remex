package shuttle.lambda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.service.dsl.IllegalStateException
import shuttle.lambda.dsl.Accumulate
import shuttle.lambda.dsl.Attempt
import shuttle.lambda.dsl.Authorize
import shuttle.lambda.dsl.Bind
import shuttle.lambda.dsl.Each
import shuttle.lambda.dsl.ForEachSuspending
import shuttle.lambda.dsl.Guarded
import shuttle.lambda.dsl.Index
import shuttle.lambda.dsl.Pause
import shuttle.lambda.dsl.Retain
import shuttle.lambda.dsl.Rows
import shuttle.lambda.dsl.RunStored
import shuttle.lambda.dsl.Store
import shuttle.lambda.dsl.StoreSuspending
import shuttle.lambda.dsl.Twice
import shuttle.lambda.dsl.Visit
import shuttle.server.ExpiredLambdaException
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class LambdaTest {

    // A lambda writes the variables it captures, like a Kotlin one.
    @Test
    fun sharedVariables() = lambdas { client, _ ->
        val summed by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Each(count) { number ->
                total = total + number
            }

            Return(total)
        }

        assertEquals(0 + 1 + 2 + 3, summed(4))
    }

    // A lambda with a receiver gets it as a context: its members are called like in Kotlin, the
    // block scope staying the receiver.
    @Test
    fun receiverLambda() = lambdas { client, _ ->
        val visited by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Visit(count) { value ->
                total = total + Index() + value
            }

            Return(total)
        }

        assertEquals((0 + 1 + 2) + (0 + 10 + 20), visited(3))
    }

    // The result of a lambda goes back to the server function.
    @Test
    fun predicate() = lambdas { client, _ ->
        val evens by client.programs.creating(Int.adapter, Int.adapter) { limit ->
            val numbers by ListOf(Literal(1), Literal(2), Literal(3), Literal(4))
            val kept by numbers.Retain { number -> number.Rem(Literal(2)).Equals(Literal(0)) }

            Return(kept.Size + limit)
        }

        assertEquals(2, evens(0))
    }

    // A suspend lambda runs on the program thread, whatever the context calling it.
    @Test
    fun suspendLambda() = lambdas { client, _ ->
        val summed by client.programs.creating(Int.adapter, Int.adapter) { offset ->
            var total by offset
            val numbers by ListOf(Literal(1), Literal(2), Literal(3))

            numbers.ForEachSuspending { number ->
                total = total + number + Pause()
            }

            Return(total)
        }

        assertEquals(10 + 6 + 3, summed(10))
    }

    // The server lends a handle to each call.
    @Test
    fun handleValues() = lambdas { client, _ ->
        val indexes by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Rows(count) { row ->
                total = total + row.Index()
            }

            Return(total)
        }

        assertEquals(0 + 1 + 2, indexes(3))
    }

    // A lambda of two values gives a model.
    @Test
    fun modelResult() = lambdas { client, _ ->
        val folded by client.programs.creating(Int.adapter, Int.adapter) { start ->
            val numbers by ListOf(Literal(1), Literal(2), Literal(3))

            Return(Accumulate(numbers) { total, number -> Step(total + number + start) })
        }

        assertEquals(((0 + 1 + 1) + 2 + 1) + 3 + 1, folded(1))
    }

    // The server function catches what the program throws, as the Kotlin throwable it stands for.
    @Test
    fun serverCatch() = lambdas { client, _ ->
        val attempted by client.programs.creating(Int.adapter, String.adapter) { code ->
            Return(Attempt { Throw(IllegalStateException(code.ToString())) })
        }

        assertEquals("caught 7", attempted(7))
    }

    // A failure crosses the finally of the server function, then the program catches its own.
    @Test
    fun programCatch() = lambdas { client, service ->
        val guarded by client.programs.creating(Int.adapter, String.adapter) { code ->
            var label by "none"

            Try<Unit> {
                Guarded { Throw(IllegalStateException(code.ToString())) }
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.data.message
            }

            Return(label)
        }

        assertEquals("caught 5", guarded(5))
        assertEquals(1, service.finallies)
    }

    // A lambda the server keeps runs during a later call of its program, and once the program
    // ended, as an event.
    @Test
    fun storedLambda() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Store { value + Literal(1) }
            Return(RunStored())
        }

        assertEquals(8, stored(7))
        assertEquals(8, service.stored!!())
    }

    // The variables a kept lambda captured live as long as it, like Kotlin's, so each event sees
    // what the previous one wrote. An event may call service functions.
    @Test
    fun eventState() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { start ->
            var count by start

            Store {
                count = count + Literal(1)
                Twice(count)
            }

            Return(count)
        }

        assertEquals(10, stored(10))
        assertEquals(22, service.stored!!())
        assertEquals(24, service.stored!!())
    }

    // A lambda one program keeps runs as an event while another program calls it, like a busy
    // handler set by one program and triggered by the statement of another.
    @Test
    fun crossProgram() = lambdas { client, _ ->
        val setter by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Store { Twice(value) }
            Return(value)
        }

        val trigger by client.programs.creating(Int.adapter, Int.adapter) { offset ->
            Return(RunStored() + offset)
        }

        assertEquals(4, setter(4))
        assertEquals(8 + 1, trigger(1))
        assertEquals(8 + 2, trigger(2))
    }

    // A kept suspend lambda runs as an event too, its caller suspending meanwhile, on every
    // platform.
    @Test
    fun storedSuspendLambda() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            StoreSuspending { value + Pause() }
            Return(value)
        }

        assertEquals(5, stored(5))
        assertEquals(5 + 1, service.storedSuspending!!())
    }

    // Once the session of its program ended, a kept lambda expired.
    @Test
    fun expiredLambda() = runTest {
        val transport = MemoryTransport()
        val service = LambdaServerService()
        val server = ShuttleServer(LambdaServerEnvironment(service), transport)
        val client = ShuttleClient(LambdaClientEnvironment(), transport)

        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Store { value }
            Return(value)
        }

        assertEquals(3, stored(3))

        client.close()

        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) {
                while (true) {
                    try {
                        val _ = service.stored!!()
                        delay(10)
                    } catch (_: ExpiredLambdaException) {
                        break
                    }
                }
            }
        }

        server.close()
        transport.close()
    }

    // Like Kotlin, a lambda that is not suspend cannot call a suspend function.
    @Test
    fun suspendCallRefused() = lambdas { client, _ ->
        val refused by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Each(count) { _ ->
                total = total + Pause()
            }

            Return(total)
        }

        val failure = assertFailsWith<IllegalStateException> { refused(1) }
        assertTrue("pause" in failure.message.orEmpty(), failure.message)
    }

    // A nullable lambda defaults to null, which the server gets when the program leaves it out.
    @Test
    fun nullableLambda() = lambdas { client, _ ->
        val bound by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var cleaned by 0

            val _ = Bind(value)
            val _ = Bind(value) { bound -> cleaned = cleaned + bound }

            Return(cleaned)
        }

        assertEquals(4, bound(4))
    }

    // A lambda takes up to Kotlin's 22 values.
    @Test
    fun manyValues() = lambdas { client, _ ->
        val authorized by client.programs.creating(Long.adapter, String.adapter) { limit ->
            Return(
                Authorize { action, database, detail, read, size ->
                    detail.IsNull() And read And (size LessThanOrEqual limit) And
                        (action Equals Literal(1)) And (database Equals Literal("main"))
                }
            )
        }

        assertEquals("true false", authorized(7))
        assertEquals("false false", authorized(6))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun lambdas(
        block: suspend (ShuttleClient<LambdaClientEnvironment>, LambdaServerService) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val service = LambdaServerService()
        val server = ShuttleServer(LambdaServerEnvironment(service), transport)
        val client = ShuttleClient(LambdaClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
