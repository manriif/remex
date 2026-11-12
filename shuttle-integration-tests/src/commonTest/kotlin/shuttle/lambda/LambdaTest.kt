package shuttle.lambda

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.service.dsl.IllegalStateException
import shuttle.lambda.dsl.Accumulate
import shuttle.lambda.dsl.Attempt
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
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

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

    // A lambda may run during a later call of its program, never once the program ended.
    @Test
    fun storedLambda() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Store { value + Literal(1) }
            Return(RunStored())
        }

        assertEquals(8, stored(7))

        val failure = assertFailsWith<IllegalStateException> { service.stored!!() }
        assertTrue("service function" in failure.message.orEmpty(), failure.message)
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
