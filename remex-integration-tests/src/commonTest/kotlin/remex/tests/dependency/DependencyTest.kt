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
package remex.tests.dependency

import kotlinx.coroutines.test.runTest
import remex.annotation.RemexGeneratedApi
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.invocable.invoke
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.TestTransport
import remex.tests.dependency.clock.ClockStoppedException
import remex.tests.dependency.clock.ZoneUnknownException
import remex.tests.dependency.clock.dsl.ClockStopped
import remex.tests.dependency.clock.dsl.Now
import remex.tests.dependency.clock.dsl.Start
import remex.tests.dependency.clock.now
import remex.tests.dependency.clock.shut
import remex.tests.dependency.dsl.Elapsed
import remex.tests.dependency.dsl.Label
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DependencyTest {

    // The environment reaches the clock through the calendar.
    @Test
    fun directCall() = calendar { client ->
        assertEquals(42, client.now())
    }

    // A program mixes both services, and passes a clock resource to the calendar.
    @Test
    fun program() = calendar { client ->
        val moment by client.programs.creating(output = Moment) {
            Return(Moment(Label(Now()), Elapsed(Start())))
        }

        val result = moment()

        assertEquals("at 42", result.label)
        assertEquals(7, result.elapsed)
    }

    // A function fails with a fault of a service that its own service depends on.
    @Test
    fun dependencyFault() = calendar { client ->
        val failure = assertFailsWith<ClockStoppedException> { client.label(-3) }
        assertEquals(-3, failure.at)
    }

    // A program catches that failure by the fault of the dependency.
    @Test
    fun caughtDependencyFault() = calendar { client ->
        val stopped by client.programs.creating(Long.adapter, Long.adapter) { value ->
            var label by ""
            var at by 0L

            Try {
                label = Label(value)
            }.Catch(ClockStopped) { throwable ->
                val error by throwable
                at = error.Data.At
            }

            at
        }

        assertEquals(-3, stopped(-3))
        assertEquals(0, stopped(3))
    }

    // So does the fault of a service that the dependency depends on.
    @Test
    fun transitiveDependencyFault() = calendar { client ->
        val failure = assertFailsWith<ZoneUnknownException> { client.label(0) }
        assertEquals("nowhere", failure.zone)
    }

    // The dependency does not depend on the calendar, so no fault of the calendar is tried for
    // its functions: the exception crosses as its Kotlin parent.
    @Test
    fun dependentFault() = calendar { client ->
        val failure = assertFailsWith<IllegalStateException> { client.shut(5) }

        assertEquals(IllegalStateException::class, failure::class)
        assertEquals("Closed on 5", failure.message)
    }

    // An environment written by hand that leaves out a dependency of a service is refused.
    @OptIn(RemexGeneratedApi::class)
    @Test
    fun missingDependency() {
        val environment = ServerEnvironmentDefinition<Unit> {
            register("test.CalendarService", { CalendarServerService() }, CalendarServerService)
        }

        val transport = TestTransport()

        val failure = assertFailsWith<IllegalStateException> {
            RemexServer.local(environment, transport)
        }

        transport.close()

        assertEquals(
            "Service test.CalendarService depends on the service test.ClockService, which the " +
                    "environment does not register",
            failure.message
        )
    }

    // The server environment builds the clock itself.
    private fun calendar(block: suspend (RemexClient<CalendarClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(
                CalendarServerEnvironment { CalendarServerService() },
                transport
            )

            val client = RemexClient(CalendarClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
