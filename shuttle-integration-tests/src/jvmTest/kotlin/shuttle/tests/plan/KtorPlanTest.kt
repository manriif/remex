package shuttle.tests.plan

import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import shuttle.client.ShuttleClient
import shuttle.server.ShuttleServer
import shuttle.transport.ktor.client.KtorClientTransport
import shuttle.transport.ktor.server.KtorServerTransport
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
                webSocket("/shuttle") {
                    transport.serve(this, call.request.headers["X-Plan"] == "paid")
                }
            }
        }

        val server = ShuttleServer.remote(
            PlanServerEnvironment { PaidPlanServerService(paid = it.metadata) },
            transport
        )

        val http = createClient { install(ClientWebSockets) }
        val free = ShuttleClient(PlanClientEnvironment(), KtorClientTransport(http, "/shuttle"))

        val paid = ShuttleClient(
            PlanClientEnvironment(),
            KtorClientTransport(http, "/shuttle") { headers.append("X-Plan", "paid") }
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
