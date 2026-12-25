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

import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.TestApplication
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import kotlinx.coroutines.runBlocking
import remex.transport.ClientTransport
import remex.transport.ServerTransport
import remex.transport.ktor.client.KtorClientTransport
import remex.transport.ktor.server.KtorServerTransport
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets

// The Ktor transports over Ktor's test engine, which opens no port.
class KtorTestTransport private constructor(
    private val server: KtorServerTransport<Unit>,
    private val application: TestApplication
) : TestTransport,
    ClientTransport by KtorClientTransport(
        client = application.createClient { install(ClientWebSockets) },
        url = "/remex"
    ),
    ServerTransport<Unit> by server {

    constructor(server: KtorServerTransport<Unit> = KtorServerTransport()) : this(
        server = server,
        application = TestApplication {
            application {
                install(WebSockets)

                routing {
                    webSocket("/remex") { server.serve(this, Unit) }
                }
            }
        }
    )

    override val flowWindow: Int = 1024

    override fun close() {
        server.close()
        runBlocking { application.stop() }
    }
}
