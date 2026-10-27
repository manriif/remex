package shuttle.server.service

import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction

// A service implementation, as the handshake and the calls see it.
// The client finds a function by its name and signature, and a fault by its name.
public class ServerService(
    internal val id: String,
    internal val functions: List<ServerFunction>,
    internal val faults: List<ServerFault<*>>
) {

    init {
        require(functions.distinctBy { it.name to it.signature }.size == functions.size) {
            "Service $id declares a function twice"
        }

        require(faults.distinctBy(ServerFault<*>::name).size == faults.size) {
            "Service $id declares a fault twice"
        }
    }
}
