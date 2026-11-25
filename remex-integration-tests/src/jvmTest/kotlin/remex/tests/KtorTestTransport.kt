package remex.tests

import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.TestApplication
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import kotlinx.coroutines.runBlocking
import remex.transport.ClientTransport
import remex.transport.Connection
import remex.transport.ServerTransport
import remex.transport.ktor.client.KtorClientTransport
import remex.transport.ktor.server.KtorServerTransport

// The Ktor transports over Ktor's test engine, which opens no port.
class KtorTestTransport private constructor(
    private val server: KtorServerTransport<Unit>,
    private val application: TestApplication
) : TestTransport,
    ClientTransport by KtorClientTransport(
        client = application.createClient { install(ClientWebSockets) },
        url = "/remex"
    ),
    ServerTransport<Connection> by server {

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
