package shuttle

import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.primitive.adapter
import shuttle.client.dsl.reference.StringReference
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

class ShuttleTest {

    @Test
    fun test() = runTest {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientEnvironment, memory.source, memory.sink, debug = true)

        // Inlined into the main program, so its variables show the call site in their scope.
        val report by client.programs.creating {
            val prefix by Constant("report: ")
            Echo(prefix + "done")
        }

        val myProgram by client.programs.creating {
            val text by Constant("  Shuttle Bytecode  ")
            var total by Mutable(0)
            var attempts by Mutable(0)
            val mutex = Mutex()

            // Emits the squares of 1 to 10 from a producer task.
            val squares = Produce(Int.adapter) { collector ->
                For(Literal(1)..Literal(10)) { _, index ->
                    collector.Emit(index * index)
                }
            }

            // Sums the even squares below 50, from a task, under the mutex.
            val summer = Launch {
                For(squares) { loop, square ->
                    val value by square.asReference()

                    If(value GreaterThan Literal(50)) {
                        loop.Break()
                    }

                    If((value % Literal(2)) Equals Literal(0)) {
                        mutex.WithLock {
                            total += value
                        }
                    }
                }
            }

            val normalized = Async {
                text.Trim().Lowercase()
            }

            summer.Join()

            val name by normalized.Await()

            val size by When {
                (total GreaterThan Literal(100)) { Literal("large") }
                (total GreaterThan Literal(10)) { Literal("medium") }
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

                    total = total.CoerceIn(Literal(0), Literal(40))
                    loop.Continue()
                }.Catch(IllegalStateException) { throwable ->
                    Echo("giving up")
                    Throw(throwable)
                }.Finally {
                    Echo(Literal("attempt ") + attempts.ToString())
                }

                While(total LessThan Literal(40))
            }

            For(Literal(3) DownTo Literal(1)) { _, countdown ->
                Echo(name + " " + size + " " + countdown.ToString())
            }

            report()

            If(name.StartsWith("shuttle")) {
                Abort(total)
            }
        }

        println(myProgram)
        client.close()
        memory.close()
    }
}
