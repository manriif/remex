package shuttle.server.session

import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.server.service.ServerService

// A service as one client numbers it: functions and faults sit at the client's indexes.
internal class ConnectedService(
    val service: ServerService,
    val functions: List<ServerFunction>,
    val faults: List<ServerFault<*>>
)
