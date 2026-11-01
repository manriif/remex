package shuttle.server.service

import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction

// A service implementation, as the handshake and the calls see it.
// Functions and faults keep their declaration order, which the handshake checks.
internal class ServerService(
    val id: String,
    val functions: List<ServerFunction>,
    val faults: List<ServerFault<*>>
)
