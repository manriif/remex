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
package remex.tests

import kotlinx.coroutines.test.runTest
import remex.LimitExceededException
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.ContainsMatchIn
import remex.client.stdlib.dsl.Repeat
import remex.client.stdlib.dsl.ToRegex
import remex.server.RemexServer
import remex.server.ServerLimits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A regex reads its input through the instructions of its invocation, so one that backtracks stops
// like a loop. JS hands the input whole to its own engine, which nothing interrupts, so this runs
// on the JVM, not in common.
class RegexLimitTest {

    @Test
    fun backtracking() = runTest {
        val transport = TestTransport()
        val limits = ServerLimits(instructions = 1_000_000)
        val server = RemexServer.remote(RoundTripServerEnvironment(), transport, { limits })
        val client = RemexClient(RoundTripClientEnvironment(), transport)

        try {
            // The backreference keeps the engine of the JVM from cutting the backtracking short.
            val matching by client.programs.creating(Int.adapter, Boolean.adapter) { length ->
                Return(Literal("(a*)*\\1b").ToRegex().ContainsMatchIn(Literal("a").Repeat(length)))
            }

            assertEquals(false, matching(10))

            val exceeded = assertFailsWith<LimitExceededException> { matching(40) }
            assertEquals("instructions", exceeded.limit)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
