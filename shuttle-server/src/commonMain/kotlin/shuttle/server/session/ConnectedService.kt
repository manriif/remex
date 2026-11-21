package shuttle.server.session

import shuttle.server.fault.BoundFault
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.server.service.ServerService

// A service as one client numbers it: functions and faults sit at the client's indexes. The
// functions and every concrete fault are bound to the instance of the session.
internal class ConnectedService(
    val service: ServerService<*>,
    val functions: List<ServerFunction>,
    val faults: List<ServerFault<*>>,
    val bound: List<BoundFault>
)
