/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.tests.lambda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.client.dsl.Literal
import remex.client.stdlib.dsl.IllegalStateException
import remex.reference.IntReference
import remex.reference.SealedReference
import remex.server.ExpiredLambdaException
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.lambda.dsl.Accumulate
import remex.tests.lambda.dsl.AddListener
import remex.tests.lambda.dsl.Attempt
import remex.tests.lambda.dsl.Authorize
import remex.tests.lambda.dsl.Bind
import remex.tests.lambda.dsl.Confirm
import remex.tests.lambda.dsl.CountDown
import remex.tests.lambda.dsl.Each
import remex.tests.lambda.dsl.EachBlocking
import remex.tests.lambda.dsl.EachLater
import remex.tests.lambda.dsl.Entries
import remex.tests.lambda.dsl.Expand
import remex.tests.lambda.dsl.ForEachSuspending
import remex.tests.lambda.dsl.Guarded
import remex.tests.lambda.dsl.Index
import remex.tests.lambda.dsl.Keep
import remex.tests.lambda.dsl.Labels
import remex.tests.lambda.dsl.Pairs
import remex.tests.lambda.dsl.Pause
import remex.tests.lambda.dsl.Ping
import remex.tests.lambda.dsl.Publish
import remex.tests.lambda.dsl.RemoveListener
import remex.tests.lambda.dsl.Retain
import remex.tests.lambda.dsl.Retry
import remex.tests.lambda.dsl.Rows
import remex.tests.lambda.dsl.RunStored
import remex.tests.lambda.dsl.Skips
import remex.tests.lambda.dsl.Steps
import remex.tests.lambda.dsl.Store
import remex.tests.lambda.dsl.StoreSuspending
import remex.tests.lambda.dsl.Tokens
import remex.tests.lambda.dsl.Triples
import remex.tests.lambda.dsl.Twice
import remex.tests.lambda.dsl.Unwatch
import remex.tests.lambda.dsl.Visit
import remex.tests.lambda.dsl.Watch
import remex.tests.lambda.dsl.Weight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class LambdaTest {

    // A lambda writes the variables it captures, like a Kotlin one.
    @Test
    fun sharedVariables() = lambdas { client, _ ->
        val summed by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Each(count) { number ->
                total += number
            }

            Return(total)
        }

        assertEquals(0 + 1 + 2 + 3, summed(4))
    }

    // A lambda with a receiver gets it as a context: its members are called like in Kotlin, a
    // var included, the block scope staying the receiver.
    @Test
    fun receiverLambda() = lambdas { client, _ ->
        val visited by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Visit(count) { value ->
                Weight = value
                total = total + Index() + Weight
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
            val kept by numbers.Retain { it.Rem(Literal(2)).Equals(Literal(0)) }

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
                total += row.Index()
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

            Return(Accumulate(numbers) { total, number ->
                Step(total + number + start)
            })
        }

        assertEquals(((0 + 1 + 1) + 2 + 1) + 3 + 1, folded(1))
    }

    // A lambda gives a nullable value, a collection or a nullable model, like a Kotlin lambda.
    @Test
    fun results() = lambdas { client, _ ->
        val given by client.programs.creating(Int.adapter, String.adapter) { count ->
            val labels by Labels(count) { value ->
                val label by If(value Equals Literal(1)) {
                    Optional(value.ToString())
                }.Else {
                    Null
                }

                label
            }

            val expanded by Expand(count) { ListOf(it, it * Literal(10)) }

            val steps by Steps(count) { value ->
                val step by If(value GreaterThan Literal(0)) { Optional(Step(value)) }.Else { Null }

                step
            }

            Return(labels.ToString() + "," + expanded.ToString() + "," + steps.ToString())
        }

        assertEquals("[none, 1, none],[0, 0, 1, 10, 2, 20],3", given(3))
    }

    // A lambda gives pairs, triples and nullable values of every kind, like a Kotlin lambda.
    @Test
    fun shapedResults() = lambdas { client, _ ->
        val given by client.programs.creating(Int.adapter, String.adapter) { count ->
            val pairs by Pairs(count) { value ->
                val first by If(value Equals Literal(1)) { Optional(value) }.Else { Null }

                val pair by If(value GreaterThan Literal(0)) {
                    Optional(first To Step(value * Literal(2)))
                }.Else {
                    Null
                }

                pair
            }

            val triples by Triples(count) { value ->
                val numbers by If(value GreaterThan Literal(0)) {
                    Optional(ListOf(value))
                }.Else {
                    Null
                }

                val priority by If(value Equals Literal(1)) {
                    Optional(Literal(Priority.High))
                }.Else {
                    Null
                }

                Triple(value.ToString(), numbers, priority)
            }

            val entries by Entries(count) { value ->
                val entries by If(value GreaterThan Literal(0)) {
                    Optional(MapOf(value.ToString() To value))
                }.Else {
                    Null
                }

                entries
            }

            val kept by Keep(count) { row ->
                val kept by If(row.Index() GreaterThan Literal(0)) { Optional(row) }.Else { Null }
                kept
            }

            val tokens by Tokens(count) { value ->
                val token by If<SealedReference<Token?>>(value Equals Literal(0)) {
                    Null
                }.ElseIf(value Equals Literal(1)) {
                    Token.Word(value.ToString())
                }.Else {
                    Token.End()
                }

                token
            }

            val skips by Skips(count) { value ->
                val skip by If(value GreaterThan Literal(0)) { Optional(Skip()) }.Else { Null }
                skip
            }

            val text = pairs.ToString() + ";" + triples.ToString() + ";" + entries.ToString()
            val more = kept.ToString() + ";" + tokens.ToString() + ";" + skips.ToString()

            Return(text + ";" + more)
        }

        assertEquals(
            "[none, 1:2, null:4];[0/null/null, 1/[1]/High, 2/[2]/null];[none, 1=1, 2=2];" +
                "[1, 2];[none, word 1, end];[false, true, true]",
            given(3)
        )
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

            Try {
                Guarded { Throw(IllegalStateException(code.ToString())) }
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.Data.Message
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

    // A function that blocks its thread calls its lambda on every platform: on its own thread
    // where threads exist, in place elsewhere. The lambda writes a variable of its program.
    @Test
    fun blockingLambda() = lambdas { client, _ ->
        val summed by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0
            EachBlocking(count) { total += it }

            Return(total)
        }

        assertEquals(0 + 1 + 2 + 3, summed(4))
    }

    // The variables a kept lambda captured live as long as it, like Kotlin's, so each event sees
    // what the previous one wrote. An event may call service functions.
    @Test
    fun eventState() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { start ->
            var count by start

            Store {
                count += Literal(1)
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
                count += Literal(1)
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
                total += added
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
                total += added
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
                    total += added * factor
                }

                AddListener(listener)
            }

            val plain: BlockScope<Nothing>.(IntReference) -> Unit = { added ->
                total += added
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
            Watch(input.Watcher)
            Watch(input.Watcher)
            val watched by Ping(Literal(1))
            Unwatch(input.Watcher)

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

        assertEquals(3, client.progress(3) { done, total ->
            reports += "$done/$total"
        })

        assertEquals(listOf("1/3", "2/3", "3/3"), reports)

        val failure = assertFailsWith<IllegalStateException> {
            client.confirm("c") { error("refused") }
        }

        assertEquals("refused", failure.message)

        val asked by client.programs.creating(Ask, String.adapter) { ask ->
            Confirm(ask.Name, ask.Ask) + " " + Confirm(Literal("z"), ask.Ask)
        }

        assertEquals("kept y dropped z", asked(Ask("y") { it == "y" }))

        val best = client.choose(Pick("a", 1), Pick("b", 2)) { first, second ->
            if (second != null && second.score > first.score) second else first
        }

        assertEquals("b 2", best)

        assertEquals("none", client.choose(Pick("a", 1), null) { _, _ ->
            null
        })
    }

    // A callback the client may leave out, from a direct call or from the input of a program,
    // which may leave it out too.
    @Test
    fun optionalCallbacks() = lambdas { client, _ ->
        val reported = mutableListOf<Int>()

        assertEquals(2, client.countDown(2) { reported += it })
        assertEquals(listOf(2, 1), reported)
        assertEquals(-3, client.countDown(3))

        val counted by client.programs.creating(Countdown, Int.adapter) { countdown ->
            CountDown(countdown.Count, countdown.Report) * Literal(10) + CountDown(Literal(4))
        }

        assertEquals(-10 - 4, counted(Countdown(1)))
        assertEquals(10 - 4, counted(Countdown(1) { reported += it }))
        assertEquals(listOf(2, 1, 1), reported)
    }

    // A callback takes and gives enums and composites of the stdlib, nullable too, from a direct
    // call or from the input of a program.
    @Test
    fun mappedCallbacks() = lambdas { client, _ ->
        val decide: suspend (Priority, Duration?) -> Priority? = { priority, delay ->
            when {
                delay == null -> null
                delay > 1.seconds -> priority
                else -> Priority.High
            }
        }

        assertEquals("none, High, Low", client.retry(3, decide))

        val decided by client.programs.creating(Policy, String.adapter) { policy ->
            Retry(policy.Attempts, policy.Decide)
        }

        assertEquals("none, High", decided(Policy(2, decide)))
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

    // Once its program ended, the body of a kept lambda still passes lambdas of its own to
    // functions, like a handler that runs a query with a row callback: to a function that returns
    // fast, and to one that blocks its thread.
    @Test
    fun storedLambdaPassesLambdas() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Store {
                var total by value
                Each(Literal(3)) { total += it }
                EachBlocking(Literal(3)) { total += it }

                total
            }

            Return(value)
        }

        assertEquals(10, stored(10))
        assertEquals(10 + 3 + 3, service.stored!!())
    }

    // A kept suspend lambda does the same. It also passes a lambda to a suspend function that
    // calls it once it resumed, and a suspend lambda to a suspend function.
    @Test
    fun storedSuspendLambdaPassesLambdas() = lambdas { client, service ->
        val stored by client.programs.creating(Int.adapter, Int.adapter) { value ->
            StoreSuspending {
                var total by value
                val numbers by ListOf(Literal(1), Literal(2))

                Each(Literal(3)) { total += it }
                EachBlocking(Literal(3)) { total += it }
                EachLater(Literal(3)) { total += it }
                numbers.ForEachSuspending { total += it }

                total
            }

            Return(value)
        }

        assertEquals(10, stored(10))
        assertEquals(10 + 3 + 3 + 3 + 3, service.storedSuspending!!())
    }

    // Once the session of its program ended, a kept lambda expired.
    @Test
    fun expiredLambda() = runTest {
        val transport = TestTransport()
        val service = LambdaServerService()
        val server = RemexServer.local(LambdaServerEnvironment { service }, transport)
        val client = RemexClient(LambdaClientEnvironment(), transport)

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
                        delay(10.milliseconds)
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
                total += pauseBehindFunction()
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
            val _ = Bind(value) { cleaned += it }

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
        block: suspend (RemexClient<LambdaClientEnvironment>, LambdaServerService) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val service = LambdaServerService()
        val server = RemexServer.local(LambdaServerEnvironment { service }, transport)
        val client = RemexClient(LambdaClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

// The compiler refuses a suspending call that it sees in a lambda that is not suspend. Behind a
// function it does not see the call, so the client is the one that refuses it.
context(provider: LambdaClientService.Provider, scope: ExpressionScope<*>)
private fun pauseBehindFunction(): IntReference = Pause()
