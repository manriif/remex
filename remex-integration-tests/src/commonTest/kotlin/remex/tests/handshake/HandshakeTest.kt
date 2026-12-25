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
package remex.tests.handshake

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.TestTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A refused client learns why its service does not match the server.
class HandshakeTest {

    @Test
    fun retypedFunction() = refused(
        environment = RetypedServerEnvironment { RetypedServerService() },
        reason = "Function echo of service test.HandshakeService is not offered, or has " +
                "another signature on the server"
    )

    @Test
    fun removedFault() = refused(
        environment = TruncatedServerEnvironment { TruncatedServerService() },
        reason = "Fault other of service test.HandshakeService is not offered"
    )

    // A fault of another model is another fault, whatever its name.
    @Test
    fun changedFault() = refused(
        environment = ChangedServerEnvironment { ChangedServerService() },
        reason = "Fault group of service test.HandshakeService is not offered"
    )

    // A composite is checked before a program asks the server for its text or its order.
    @Test
    fun missingComposite() = runTest {
        val transport = TestTransport()

        val environment: ServerEnvironmentDefinition<Unit> =
            ReorderedServerEnvironment { ReorderedServerService() }

        val server = RemexServer.local(environment, transport)
        val client = RemexClient(CompositeClientEnvironment(), transport)

        try {
            val failure = assertFailsWith<IllegalStateException> { client.echo(1) }

            assertEquals(
                "The server refused the connection: Composite Code of service " +
                        "test.HandshakeService is not declared by the server, or with another " +
                        "mapper or transfer",
                failure.message
            )
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    // Faults match by name and model, so a server may reorder them, like its functions.
    @Test
    fun reorderedFaults() = runTest {
        val transport = TestTransport()

        val environment: ServerEnvironmentDefinition<Unit> =
            ReorderedServerEnvironment { ReorderedServerService() }

        val server = RemexServer.local(environment, transport)
        val client = RemexClient(HandshakeClientEnvironment(), transport)

        try {
            assertEquals(1, client.echo(1))
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun refused(environment: ServerEnvironmentDefinition<Unit>, reason: String) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(environment, transport)
        val client = RemexClient(HandshakeClientEnvironment(), transport)

        try {
            val failure = assertFailsWith<IllegalStateException> { client.echo(1) }
            assertEquals("The server refused the connection: $reason", failure.message)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
