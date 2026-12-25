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
@file:OptIn(RemexTransportApi::class)

package remex.tests

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.RemexTransportApi
import remex.transport.Sink
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallTest {

    // A program crosses once per server. A server that holds no program asks the clients that
    // connect for their binaries, so the first session sends its binary with its install, in no
    // message more than a later session, which sends the hash of the program that the server
    // knows. A session whose program the server misses sends the binary once asked, in one
    // message more.
    @Test
    fun byHash() = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(RoundTripServerEnvironment(), transport)
        val first = CountingTransport(transport)
        val second = CountingTransport(transport)
        val third = CountingTransport(transport)

        try {
            assertEquals(6, doubled(first))
            assertEquals(6, doubled(second))
            assertEquals(9, multiplied(third, factor = 3))

            assertEquals(first.sent, second.sent)
            assertEquals(second.sent + 1, third.sent)
        } finally {
            server.close()
            transport.close()
        }
    }
}

// Counts the messages its connections send.
private class CountingTransport(private val transport: ClientTransport) : ClientTransport {

    var sent = 0

    override suspend fun connect(): ClientConnection {
        val connection = transport.connect()

        return object : ClientConnection by connection {

            override suspend fun send(message: Sink.() -> Unit) {
                sent++
                connection.send(message)
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Program
///////////////////////////////////////////////////////////////////////////

// Doubles a value with a program of a client over the transport.
internal suspend fun doubled(transport: ClientTransport): Int = multiplied(transport, factor = 2)

// Each factor makes another program, with another binary.
private suspend fun multiplied(transport: ClientTransport, factor: Int): Int {
    val client = RemexClient(RoundTripClientEnvironment(), transport)

    val multiplied by client.programs.creating(Int.adapter, Int.adapter) { value ->
        Return(value * Literal(factor))
    }

    return try {
        multiplied(3)
    } finally {
        client.close()
    }
}
