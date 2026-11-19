package shuttle.tests.stdlib

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.ClassCastException
import shuttle.client.stdlib.dsl.GetValue
import shuttle.client.stdlib.dsl.IllegalArgumentException
import shuttle.client.stdlib.dsl.IllegalStateException
import shuttle.client.stdlib.dsl.NoSuchElementException
import shuttle.client.stdlib.dsl.RuntimeException
import shuttle.client.stdlib.dsl.Throwable
import shuttle.server.ShuttleServer
import shuttle.tests.RoundTripClientEnvironment
import shuttle.tests.RoundTripServerEnvironment
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class ThrowableTest {

    // Like Kotlin, a caught throwable gives its message and its cause, which is tested and
    // narrowed to a fault with is, as and as?.
    @Test
    fun cause() = run { client ->
        val cause by client.programs.creating(String.adapter, String.adapter) { text ->
            var found by "none"
            var checks by "none"

            Try<Unit> {
                Try<Unit> {
                    Throw(IllegalStateException(text))
                }.Catch(IllegalStateException) { throwable ->
                    Throw(IllegalArgumentException(Literal("outer"), cause = throwable))
                }
            }.Catch(IllegalArgumentException) { throwable ->
                val inner by throwable.Cause.OrThrow()

                found = throwable.Message.OrElse(Literal("?")) + "/" +
                        inner.As(IllegalStateException).data.message.OrElse(Literal("?"))

                checks = (inner Is RuntimeException).ToString() + "/" +
                        (inner Is NoSuchElementException).ToString() + "/" +
                        inner.AsOrNull(NoSuchElementException).IsNull().ToString() + "/" +
                        inner.Cause.IsNull().ToString()
            }

            found + "/" + checks
        }

        assertEquals("outer/inner/true/false/true/true", cause("inner"))
    }

    // A throwable of the server, caught as any throwable, gives its Kotlin message, and as fails
    // like Kotlin's with a ClassCastException.
    @Test
    fun anyThrowable() = run { client ->
        val caught by client.programs.creating(String.adapter, String.adapter) { key ->
            var message by "none"
            var cast by "none"

            Try<Unit> {
                val _ = MapOf(Literal("a") To Literal(1)).GetValue(key)
            }.Catch(Throwable) { throwable ->
                message = throwable.Message.OrElse(Literal("?"))

                Try<Unit> {
                    val wrong by throwable.As(IllegalStateException)
                    cast = wrong.Message.OrElse(Literal("?"))
                }.Catch(ClassCastException) { _ ->
                    cast = Literal("cast")
                }
            }

            message + "/" + cast
        }

        assertEquals("Key z is missing in the map./cast", caught("z"))
    }

    private fun run(block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(RoundTripServerEnvironment(), transport)
            val client = ShuttleClient(RoundTripClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
