package remex.server.session

import remex.server.fault.BoundFault
import remex.server.fault.RegisteredFault
import remex.server.function.ServerFunction
import remex.server.service.RegisteredService

/**
 * A service as one client numbers it: functions and faults sit at the client's indexes. The
 * functions and every concrete fault are bound to the instance of the session.
 */
internal class ConnectedService(
    val service: RegisteredService<*>,
    val functions: List<ServerFunction>,
    val faults: List<RegisteredFault<*>>,
    val bound: List<BoundFault>
)
