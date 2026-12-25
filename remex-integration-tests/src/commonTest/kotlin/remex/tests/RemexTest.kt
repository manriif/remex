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
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.annotation.ClientEnvironment
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.invocable.await
import remex.client.stdlib.dsl.CoerceIn
import remex.client.stdlib.dsl.IllegalStateException
import remex.client.stdlib.dsl.Lowercase
import remex.client.stdlib.dsl.StartsWith
import remex.client.stdlib.dsl.Trim
import remex.server.RemexServer
import kotlin.test.Test
import kotlin.test.assertEquals

@ClientEnvironment
interface MyClientEnvironment

@ServerEnvironment
interface MyServerEnvironment

@Model
class Order(
    val id: Int,
    val customer: String,
    val note: String?,
    val quantities: Flow<Int>,
    val lines: Flow<OrderLine>,
    val events: FlowCollector<String>,
    val receipts: FlowCollector<Receipt>
)

@Model
class OrderLine(val product: String, val price: Int, val quantity: Int)

@Model
class Receipt(val product: String, val amount: Int)

@Model
class Summary(
    val id: Int,
    val customer: String,
    val total: Int,
    val size: String,
    val note: String?,
    val flagged: Boolean
)

class RemexTest {

    @Test
    fun test() = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(MyServerEnvironment(), transport)
        val client = RemexClient(MyClientEnvironment(), transport)

        // Inlined into the main program, so its variables show the call site in their scope.
        val report by client.programs.creating {
            val prefix by "report: "
            Echo(prefix + "done")
        }

        val processOrder by client.programs.creating(Order, Summary) { order ->
            var total by 0
            var count by 0
            var attempts by 0
            val mutex by Mutex()

            // Prices the lines from a task, under the mutex, and sends a receipt for each one.
            val pricing by Launch {
                For(order.Lines) { loop, line ->
                    val amount by line.Price * line.Quantity

                    If(amount GreaterThan Literal(500)) {
                        loop.Break()
                    }

                    mutex.WithLock {
                        total += amount
                    }

                    order.Receipts.Emit(Receipt.Reference(line.Product, amount))
                }
            }

            // Sums the first three doubled quantities above 4.
            val doubled by order.Quantities.Map(Int.adapter) { it * Literal(2) }
            val large by doubled.Filter { it GreaterThan Literal(4) }
            val firstThree by large.Take(Literal(3))

            For(firstThree) { _, quantity ->
                count += quantity
            }

            // Reports how many lines and quantities were sent.
            val lineCount by order.Lines.Count()
            val texts by order.Quantities.Map(String.adapter) { it.ToString() }
            order.Events.EmitAll(texts)
            order.Events.Emit(Literal("lines: ") + lineCount.ToString())

            val customer by Async { order.Customer.Trim().Lowercase() }

            pricing.Join()

            val name by customer.Await()

            val size by When {
                (total GreaterThan Literal(1000)) { Literal("large") }
                (total GreaterThan Literal(100)) { Literal("medium") }
            }.Else {
                Literal("small")
            }

            // Retries until the total is coerced into range, failing on the third attempt.
            Do { loop ->
                attempts += Literal(1)

                Try {
                    If(attempts GreaterThanOrEqual Literal(3)) {
                        Throw(IllegalStateException(Literal("too many attempts")))
                    }

                    total = total.CoerceIn(Literal(0), Literal(400))
                    loop.Continue()
                }.Catch(IllegalStateException) { throwable ->
                    val error by throwable
                    val message by error.Data.Message
                    order.Events.Emit(Literal("giving up: ") + message)
                    Throw(IllegalStateException(Literal("order failed"), cause = error))
                }.Finally {
                    order.Events.Emit(Literal("attempt ") + attempts.ToString())
                }

                While(total LessThan Literal(400))
            }

            For(Literal(3) DownTo Literal(1)) { _, countdown ->
                order.Events.Emit(name + " " + size + " " + countdown.ToString())
            }

            report()

            If(name.StartsWith(Literal("test"))) {
                Abort(total)
            }

            Return(
                Summary(
                    id = order.Id,
                    customer = name,
                    total = total,
                    size = size,
                    note = order.Note,
                    flagged = count GreaterThan Literal(10)
                )
            )
        }

        val events = mutableListOf<String>()
        val receipts = mutableListOf<Receipt>()

        val order = Order(
            id = 7,
            customer = "  Alice ",
            note = null,
            quantities = flowOf(1, 2, 3, 4, 5),
            lines = flowOf(OrderLine("a", price = 100, quantity = 3), OrderLine("b", 50, 2)),
            events = FlowCollector(events::add),
            receipts = FlowCollector(receipts::add)
        )

        val call = processOrder.call(order)
        val summary = call.await()

        assertEquals(7, summary.id)
        assertEquals("alice", summary.customer)
        assertEquals(400, summary.total)
        assertEquals("medium", summary.size)
        assertEquals(null, summary.note)
        assertEquals(true, summary.flagged)

        assertEquals(listOf("a" to 300, "b" to 100), receipts.map { it.product to it.amount })

        val expectedEvents = listOf("1", "2", "3", "4", "5", "lines: 2", "attempt 1") +
                listOf("alice medium 3", "alice medium 2", "alice medium 1")

        assertEquals(expectedEvents, events)

        assertEquals(listOf("report: done"), call.echoes.toList())

        client.close()
        server.close()
        transport.close()
    }
}
