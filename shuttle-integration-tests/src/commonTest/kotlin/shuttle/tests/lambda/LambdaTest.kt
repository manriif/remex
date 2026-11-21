package shuttle.tests.lambda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.dsl.BlockScope
import shuttle.client.stdlib.dsl.IllegalStateException
import shuttle.reference.IntReference
import shuttle.server.ExpiredLambdaException
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.tests.lambda.dsl.Accumulate
import shuttle.tests.lambda.dsl.AddListener
import shuttle.tests.lambda.dsl.Attempt
import shuttle.tests.lambda.dsl.Authorize
import shuttle.tests.lambda.dsl.Bind
import shuttle.tests.lambda.dsl.Confirm
import shuttle.tests.lambda.dsl.Each
import shuttle.tests.lambda.dsl.ForEachSuspending
import shuttle.tests.lambda.dsl.Guarded
import shuttle.tests.lambda.dsl.Index
import shuttle.tests.lambda.dsl.Pause
import shuttle.tests.lambda.dsl.Ping
import shuttle.tests.lambda.dsl.Publish
import shuttle.tests.lambda.dsl.RemoveListener
import shuttle.tests.lambda.dsl.Retain
import shuttle.tests.lambda.dsl.Rows
import shuttle.tests.lambda.dsl.RunStored
import shuttle.tests.lambda.dsl.Store
import shuttle.tests.lambda.dsl.StoreSuspending
import shuttle.tests.lambda.dsl.Twice
import shuttle.tests.lambda.dsl.Unwatch
import shuttle.tests.lambda.dsl.Visit
import shuttle.tests.lambda.dsl.Watch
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

    // A lambda kept in a variable and passed to several calls shares the variables it captured,
    // like a Kotlin lambda passed twice.
    @Test
    fun lambdaInVariable() = lambdas { client, _ ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { start ->
            var count by start

            val action: BlockScope<Nothing>.() -> IntReference = {
                count = count + Literal(1)
                count
            }

            Store(action)
            val first by RunStored()
            Store(action)

            Return(first + RunStored())
        }

        assertEquals(11 + 12, stored(10))
    }

    // A lambda defined once gives each function it is passed to the same function, like to remove
    // a listener it added. It is created where it is defined, even when first passed in a branch.
    @Test
    fun lambdaIdentity() = lambdas { client, _ ->
        val published by client.programs.creating(Int.adapter, String.adapter) { value ->
            var total by 0

            val listener: BlockScope<Nothing>.(IntReference) -> Unit by Lambda { added ->
                total = total + added
            }

            If(value GreaterThan Literal(0)) {
                AddListener(listener)
            }

            AddListener(listener)
            val added by Publish(value)
            RemoveListener(listener)
            val removed by Publish(value)

            Return(added.ToString() + " " + removed.ToString() + " " + total.ToString())
        }

        assertEquals("1 0 5", published(5))
        assertEquals("1 0 0", published(0))
    }

    // A lambda first passed by a task the program launches is the one its definition created,
    // which the program passes too.
    @Test
    fun lambdaAcrossTasks() = lambdas { client, _ ->
        val published by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var total by 0

            val listener: BlockScope<Nothing>.(IntReference) -> Unit by Lambda { added ->
                total = total + added
            }

            val job by Launch { AddListener(listener) }
            job.Join()

            val _ = Publish(value)
            RemoveListener(listener)

            Return(Publish(value) * Literal(100) + total)
        }

        assertEquals(4, published(4))
    }

    // A definition runs each time the program reaches it, like a Kotlin lambda in a loop, so each
    // iteration defines a new lambda. A lambda held by a plain Kotlin val is new at each call.
    @Test
    fun lambdaDefinitions() = lambdas { client, _ ->
        val defined by client.programs.creating(Int.adapter, String.adapter) { value ->
            var total by 0

            For(Literal(3) DownTo Literal(1)) { _, factor ->
                val listener: BlockScope<Nothing>.(IntReference) -> Unit by Lambda { added ->
                    total = total + added * factor
                }

                AddListener(listener)
            }

            val plain: BlockScope<Nothing>.(IntReference) -> Unit = { added ->
                total = total + added
            }

            AddListener(plain)
            RemoveListener(plain)

            Return(Publish(value).ToString() + " " + total.ToString())
        }

        assertEquals("4 7", defined(1))
    }

    // A defined lambda compiles at its first call. Compiled for a suspend lambda, it may suspend,
    // so a later function taking a lambda that is not suspend refuses it. The other way works.
    @Test
    fun suspendingDefinitions() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val action: BlockScope<Nothing>.() -> IntReference by Lambda { value + Literal(1) }

            Store(action)
            StoreSuspending(action)
            Return(RunStored())
        }

        assertEquals(3, stored(2))
        assertEquals(3, service.storedSuspending!!())

        val failure = assertFailsWith<IllegalStateException> {
            val refused by client.programs.creating(Int.adapter, Int.adapter) { value ->
                val action: BlockScope<Nothing>.() -> IntReference by Lambda { value + Pause() }

                StoreSuspending(action)
                Store(action)
                Return(value)
            }

            val _ = refused(1)
        }

        val message = "Lambda 'action' suspends, so a function taking a lambda that is not " +
                "suspend cannot take it"

        assertEquals(message, failure.message)
    }

    // A callback of the input is the same one each time the program passes it, like a lambda it
    // defined.
    @Test
    fun callbackIdentity() = lambdas { client, _ ->
        val pinged by client.programs.creating(Watcher, String.adapter) { input ->
            Watch(input.watcher)
            Watch(input.watcher)
            val watched by Ping(Literal(1))
            Unwatch(input.watcher)

            Return(watched.ToString() + " " + Ping(Literal(2)).ToString())
        }

        val seen = mutableListOf<Int>()

        assertEquals("1 0", pinged(Watcher { seen += it }))
        assertEquals(listOf(1), seen)
    }

    // A callback of the client, which the server calls back while its function runs. A direct call
    // passes a lambda, a program the one its input holds. A failing callback fails the call.
    @Test
    fun clientCallbacks() = lambdas { client, _ ->
        assertEquals("kept a", client.confirm("a") { it == "a" })
        assertEquals("dropped b", client.confirm("b") { it == "a" })

        val reports = mutableListOf<String>()

        assertEquals(3, client.progress(3) { done, total -> reports += "$done/$total" })
        assertEquals(listOf("1/3", "2/3", "3/3"), reports)

        val failure = assertFailsWith<IllegalStateException> {
            client.confirm("c") { error("refused") }
        }

        assertEquals("refused", failure.message)

        val asked by client.programs.creating(Ask, String.adapter) { ask ->
            Confirm(ask.name, ask.ask) + " " + Confirm(Literal("z"), ask.ask)
        }

        assertEquals("kept y dropped z", asked(Ask("y") { it == "y" }))

        val best = client.choose(Pick("a", 1), Pick("b", 2)) { first, second ->
            if (second != null && second.score > first.score) second else first
        }

        assertEquals("b 2", best)
        assertEquals("none", client.choose(Pick("a", 1), null) { _, _ -> null })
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
        val transport = TestTransport()
        val service = LambdaServerService()
        val server = ShuttleServer.local(LambdaServerEnvironment { service }, transport)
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
        val transport = TestTransport()
        val service = LambdaServerService()
        val server = ShuttleServer.local(LambdaServerEnvironment { service }, transport)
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
