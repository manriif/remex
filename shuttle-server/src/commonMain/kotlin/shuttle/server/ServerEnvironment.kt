package shuttle.server

import shuttle.server.service.BuiltinServerServices
import shuttle.server.service.ServerService

// The services a server offers, built by the generated companion of a server environment.
// The builtin services come first.
public class ServerEnvironment(services: List<ServerService>) {

    internal val services: List<ServerService> = BuiltinServerServices + services

    init {
        require(this.services.distinctBy(ServerService::id).size == this.services.size) {
            "A service is listed twice"
        }
    }
}
