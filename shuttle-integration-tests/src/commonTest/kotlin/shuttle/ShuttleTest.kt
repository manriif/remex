package shuttle

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.asReference
import shuttle.client.invocable.await
import shuttle.client.primitive.adapter
import shuttle.client.service.dsl.CoerceIn
import shuttle.client.service.dsl.IllegalStateException
import shuttle.client.service.dsl.Lowercase
import shuttle.client.service.dsl.Trim
import shuttle.client.service.lowercase
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

@ClientEnvironment
interface MyClientEnvironment

@ServerEnvironment
interface MyServerEnvironment

@ProgramInput
class Order(
    val id: Int,
    val customer: String,
    val note: String?,
    val quantities: Flow<Int>,
    val lines: Flow<OrderLine>,
    val events: FlowCollector<String>,
    val receipts: FlowCollector<Receipt>
)

@ProgramInput
class OrderLine(val product: String, val price: Int, val quantity: Int)

@ProgramOutput
class Receipt(val product: String, val amount: Int)

@ProgramOutput
class Summary(
    val id: Int,
    val customer: String,
    val total: Int,
    val size: String,
    val note: String?,
    val flagged: Boolean
)

class ShuttleTest {

    @Test
    fun test() = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(MyServerEnvironment(), transport)
        val client = ShuttleClient(MyClientEnvironment, transport)

        // Inlined into the main program, so its variables show the call site in their scope.
        val report by client.programs.creating {
            val prefix by Constant("report: ")
            Echo(prefix + "done")
        }

        val processOrder by client.programs.creating(Order, Summary) { order ->
            var total by Mutable(0)
            var count by Mutable(0)
            var attempts by Mutable(0)
            val mutex by Mutex()

            // Prices the lines from a task, under the mutex, and sends a receipt for each one.
            val pricing by Launch {
                For(order.lines) { loop, line ->
                    val amount by line.price * line.quantity

                    If(amount GreaterThan Literal(500)) {
                        loop.Break()
                    }

                    mutex.WithLock {
                        total += amount
                    }

                    order.receipts.Emit(Receipt.Export(line.product, amount))
                }
            }

            // Sums the first three doubled quantities above 4.
            val doubled by order.quantities.Map(Int.adapter) { it * Literal(2) }
            val large by doubled.Filter(Int.adapter) { it.asReference() GreaterThan Literal(4) }
            val firstThree by large.Take(Int.adapter, Literal(3))

            For(firstThree) { _, quantity ->
                count += quantity.asReference()
            }

            // Reports how many lines and quantities were sent.
            val lineCount by order.lines.Count()
            val texts by order.quantities.Map(String.adapter) { it.ToString() }
            order.events.EmitAll(texts)
            order.events.Emit(Literal("lines: ") + lineCount.ToString())

            val customer by Async {
                Return(order.customer.Trim().Lowercase())
            }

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

                Try<Unit> {
                    If(attempts GreaterThanOrEqual Literal(3)) {
                        Throw(IllegalStateException(Literal("too many attempts")))
                    }

                    total = total.CoerceIn(Literal(0), Literal(400))
                    loop.Continue()
                }.Catch(IllegalStateException) { throwable ->
                    val error by throwable
                    val message by error.data.message.asReference()
                    order.events.Emit(Literal("giving up: ") + message)
                    Throw(IllegalStateException(Literal("order failed"), cause = error))
                }.Finally {
                    order.events.Emit(Literal("attempt ") + attempts.ToString())
                }

                While(total LessThan Literal(400))
            }

            For(Literal(3) DownTo Literal(1)) { _, countdown ->
                order.events.Emit(name + " " + size + " " + countdown.ToString())
            }

            report()

            If(name.StartsWith("test")) {
                Abort(total)
            }

            Return(
                Summary(
                    id = order.id,
                    customer = name,
                    total = total,
                    size = size,
                    note = order.note,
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

        val invocation = processOrder(order)

        val echoes = mutableListOf<String>()

        val echoing = launch(start = CoroutineStart.UNDISPATCHED) {
            invocation.echoes.collect(echoes::add)
        }

        val summary = invocation.await()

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

        echoing.cancel()
        assertEquals(listOf("report: done"), echoes)

        client.close()
        server.close()
        transport.close()
    }
}
