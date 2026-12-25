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
@file:Suppress("UNUSED_PARAMETER")

package remex.tests

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import remex.ProgramAbortedException
import remex.annotation.Model
import remex.client.RemexClient
import remex.client.dsl.reference.DeferredReference
import remex.client.dsl.reference.JobReference
import remex.client.dsl.reference.MutexReference
import remex.client.stdlib.dsl.IllegalStateException
import remex.client.stdlib.dsl.Map
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference
import remex.server.RemexServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@Model
class Limit(val value: Int)

@Model
class Stats(val sum: Int, val label: String)

@Model
class Shelf(val boxes: Flow<Box>)

@Model
class Box(val label: String, val sizes: Flow<Int>)

class InterpreterTest {

    @Test
    fun loop() = interpret { client ->
        val stats by client.programs.creating(Limit, Stats) { limit ->
            var sum by 0

            For(limit.Value DownTo Literal(1)) { _, value ->
                sum += value
            }

            val label by When {
                (sum GreaterThan Literal(50)) { Literal("large") }
            }.Else {
                Literal("small")
            }

            Return(Stats(sum, label))
        }

        val result = stats(Limit(10))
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
                label = Literal("caught ") + error.Data.Message
            }.Finally {
                label += Literal(", finally")
            }

            Return(Stats(limit.Value, label))
        }

        assertEquals("caught boom, finally", caught(Limit(1)).label)
    }

    @Test
    fun uncaught() = interpret { client ->
        val failing by client.programs.creating(Limit, Stats) { limit ->
            If(limit.Value GreaterThan Literal(0)) {
                Throw(IllegalStateException(Literal("boom")))
            }

            Return(Stats(limit.Value, Literal("unreachable")))
        }

        val failure = assertFailsWith<IllegalStateException> {
            failing(Limit(1))
        }

        assertEquals("boom", failure.message)
    }

    // A When without branches runs its Else, like Kotlin's when with only an else.
    @Test
    fun onlyElse() = interpret { client ->
        val chosen by client.programs.creating(Limit, Stats) { limit ->
            val sum by When<IntReference> { }.Else { limit.Value }
            val label by When<StringReference>(limit.Value) { }.Else { Literal("else") }

            Return(Stats(sum, label))
        }

        val result = chosen(Limit(5))
        assertEquals(5, result.sum)
        assertEquals("else", result.label)
    }

    // Like Kotlin's && and ||, And and Or skip their right side when the left one decides, so a
    // guard keeps the index in bounds.
    @Test
    fun shortCircuit() = interpret { client ->
        val guarded by client.programs.creating(Limit, Stats) { limit ->
            val numbers by MutableListOf(Literal(1), Literal(2), Literal(3))
            val index by limit.Value
            val inside by (index LessThan numbers.Size) And (numbers[index] Equals Literal(3))
            val outside by (index GreaterThanOrEqual numbers.Size) Or
                (numbers[index] Equals Literal(3))

            Return(Stats(index, inside.ToString() + Literal(",") + outside.ToString()))
        }

        assertEquals("true,true", guarded(Limit(2)).label)
        assertEquals("false,true", guarded(Limit(5)).label)
    }

    // A range held with by reads its bounds once, like any value.
    @Test
    fun heldRange() = interpret { client ->
        val ranged by client.programs.creating(Limit, Stats) { limit ->
            var last by limit.Value
            val upward by Literal(1)..last
            val downward by last DownTo Literal(1)
            var sum by 0

            last = Literal(100)

            For(upward) { _, value ->
                sum += value
            }

            For(downward) { _, value ->
                sum += value
            }

            Return(Stats(sum, (upward Contains Literal(50)).ToString()))
        }

        val result = ranged(Limit(3))
        assertEquals(12, result.sum)
        assertEquals("false", result.label)
    }

    @Test
    fun tasks() = interpret { client ->
        val counted by client.programs.creating(Limit, Stats) { limit ->
            var counter by 0
            val mutex by Mutex()

            val first by Launch {
                For(limit.Value DownTo Literal(1)) { _, _ ->
                    mutex.WithLock { counter += Literal(1) }
                }
            }

            val second by Launch {
                For(limit.Value DownTo Literal(1)) { _, _ ->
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

        val result = counted(Limit(100))
        assertEquals(200, result.sum)
        assertEquals("42", result.label)
    }

    // A deferred gives the value of its own task wherever it is held: by a variable set to the
    // deferred of another Async, or by the branch that a condition chose. The value is read once,
    // so a task launched later uses it too.
    @Test
    fun deferredValues() = interpret { client ->
        val awaited by client.programs.creating(Limit, Stats) { limit ->
            var task by Async { Stats(Literal(1), Literal("first")) }
            task = Async { Stats(Literal(2), Literal("second")) }

            val present by Async { Optional(Literal(10)) }
            val absent by Async<OptionalReference<IntReference>> { Null }
            val chosen by If(limit.Value GreaterThan Literal(0)) { present }.Else { absent }

            val held by task.Await()
            var sum by held.Sum + chosen.Await().OrElse(Literal(0))

            Launch { sum += held.Sum }.Join()

            Return(Stats(sum, held.Label))
        }

        val chosen = awaited(Limit(1))

        assertEquals(2 + 10 + 2, chosen.sum)
        assertEquals("second", chosen.label)
        assertEquals(2 + 0 + 2, awaited(Limit(0)).sum)
    }

    // A job, a deferred and a mutex start from Null and take a value later, like Kotlin's
    // var job: Job? = null.
    @Test
    fun nullTasks() = interpret { client ->
        val started by client.programs.creating(Limit, Stats) { limit ->
            var job: OptionalReference<JobReference> by Null
            var task: OptionalReference<DeferredReference<IntReference>> by Null
            var mutex: OptionalReference<MutexReference> by Null
            var sum by 0

            val absent by job.IsNull() And task.IsNull() And mutex.IsNull()

            If(limit.Value GreaterThan Literal(0)) {
                job = Optional(Launch { sum += Literal(1) })
                task = Optional(Async { limit.Value * Literal(2) })
                mutex = Optional(Mutex())
            }

            val _ = job.Let { it.Join() }

            val _ = mutex.Let { held ->
                held.Lock()
                sum += Literal(10)
                held.Unlock()
            }

            sum += task.Let { it.Await() }.OrElse(Literal(100))

            Return(Stats(sum, absent.ToString() + job.IsNull().ToString()))
        }

        val launched = started(Limit(3))

        assertEquals(1 + 10 + 6, launched.sum)
        assertEquals("truefalse", launched.label)

        val idle = started(Limit(0))

        assertEquals(100, idle.sum)
        assertEquals("truetrue", idle.label)
    }

    // Like Kotlin, a lambda giving Unit gives values without leaves, a task that never gives a
    // value gives Nothing, and a Do body that always leaves runs once.
    @Test
    fun unitAndNothing() = interpret { client ->
        val program by client.programs.creating(Limit, Stats) { limit ->
            var sum by limit.Value
            var loops by 0
            val numbers by MutableListOf(Literal(1), Literal(2), Literal(3))
            val units by numbers.Map { sum += it }
            var label by units.Size.ToString()

            val failing by Async(supervised = true) {
                Throw(IllegalStateException(Literal("boom")))
            }

            Try<Unit> {
                failing.Await()
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label += Literal(" ") + error.Data.Message
            }

            Do { loop ->
                loops += Literal(1)
                loop.Break()
            }

            Return(Stats(sum + loops, label))
        }

        val result = program(Limit(10))
        assertEquals(17, result.sum)
        assertEquals("3 boom", result.label)
    }

    @Test
    fun nestedFlows() = interpret { client ->
        val packed by client.programs.creating(Shelf, Stats) { shelf ->
            var sum by 0
            var labels by ""

            For(shelf.Boxes) { _, box ->
                labels += box.Label

                For(box.Sizes) { _, size ->
                    sum += size
                }
            }

            Return(Stats(sum, labels))
        }

        val shelf = Shelf(flowOf(Box("a", flowOf(1, 2)), Box("b", flowOf(3))))
        val result = packed(shelf)

        assertEquals(6, result.sum)
        assertEquals("ab", result.label)
    }

    @Test
    fun abort() = interpret { client ->
        val aborting by client.programs.creating(Limit, Stats) { limit ->
            Abort(limit.Value)
        }

        val failure = assertFailsWith<ProgramAbortedException> {
            aborting(Limit(3))
        }

        assertEquals(3, failure.exitCode)
    }

    private fun interpret(block: suspend (RemexClient<RoundTripClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(RoundTripServerEnvironment(), transport)
            val client = RemexClient(RoundTripClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
