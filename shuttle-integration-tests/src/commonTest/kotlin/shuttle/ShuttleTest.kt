package shuttle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.primitive.adapter
import shuttle.client.service.CoerceIn
import shuttle.client.service.IllegalStateException
import shuttle.client.service.Lowercase
import shuttle.client.service.Trim
import shuttle.client.service.IntClientService
import shuttle.client.service.StringClientService
import kotlin.test.Test

@ClientEnvironment(
    IntClientService::class,
    StringClientService::class
)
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
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientEnvironment, memory.source, memory.sink)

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
            val doubled by order.quantities.Map(Int.adapter) { quantity -> quantity * Literal(2) }
            val large by doubled.Filter(Int.adapter) { quantity -> quantity.asReference() GreaterThan Literal(4) }
            val firstThree by large.Take(Int.adapter, Literal(3))

            For(firstThree) { _, quantity ->
                count += quantity.asReference()
            }

            // Reports how many lines and quantities were sent.
            val lineCount by order.lines.Count()
            order.events.EmitAll(order.quantities.Map(String.adapter) { quantity -> quantity.ToString() })
            order.events.Emit(Literal("lines: ") + lineCount.ToString())

            val customer by Async {
                order.customer.Trim().Lowercase()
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
            DoWhile { loop ->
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
                    Throw(error)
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

        println(processOrder)
        client.close()
        memory.close()
    }
}
