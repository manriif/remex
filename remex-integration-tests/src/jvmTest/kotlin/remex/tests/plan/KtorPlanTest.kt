package remex.tests.plan

import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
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
            PlanServerEnvironment { PaidPlanServerService(paid = it.metadata) },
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
