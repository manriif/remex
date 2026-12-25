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
package remex.tests.plan

import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import remex.client.RemexClient
import remex.server.RemexServer
import remex.transport.ktor.client.KtorClientTransport
import remex.transport.ktor.server.KtorServerTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets

class KtorPlanTest {

    // The route gives each connection the plan its call asked for, which the service built for the
    // connection reads.
    @Test
    fun metadata() = testApplication {
        val transport = KtorServerTransport<Boolean>()

        application {
            install(WebSockets)

            routing {
                webSocket("/remex") {
                    transport.serve(this, call.request.headers["X-Plan"] == "paid")
                }
            }
        }

        val server = RemexServer.remote(
            PlanServerEnvironment { PaidPlanServerService(paid = it) },
            transport
        )

        val http = createClient { install(ClientWebSockets) }
        val free = RemexClient(PlanClientEnvironment(), KtorClientTransport(http, "/remex"))

        val paid = RemexClient(
            PlanClientEnvironment(),
            KtorClientTransport(http, "/remex") { headers.append("X-Plan", "paid") }
        )

        try {
            val refused = assertFailsWith<IllegalStateException> { free.open("data") }

            assertEquals("Opening data needs a paid plan", refused.message)
            assertEquals("data", paid.open("data"))
        } finally {
            free.close()
            paid.close()
            server.close()
            transport.close()
        }
    }
}
