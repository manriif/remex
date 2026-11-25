package shuttle.server.service

import shuttle.server.composite.ServerComposite
import shuttle.server.fault.FaultBinding
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServiceFunction
import shuttle.transport.Connection

// A service implementation, as the handshake and the calls see it, registered once. Each session
// binds its functions and its concrete faults to its own instance.
// The handshake matches functions by receiver, name and signature, in any order. Faults keep
// their declaration order, which the handshake checks. Composites are found by their key.
internal class ServerService<S>(
    val id: String,
    val functions: List<ServiceFunction<S>>,
    val faults: List<ServerFault<*>>,
    val bindings: List<FaultBinding<*, S>>,
    val composites: Map<Long, ServerComposite>
) {

    // By signature, which holds the receiver, the name and the wire types of a function.
    val functionsByKey: Map<Long, ServiceFunction<S>> = buildMap {
        functions.forEach { function ->
            require(put(function.signature, function) == null) {
                "Service $id declares the function ${function.name} twice"
            }
        }
    }
}


// A service of an environment, with how a session gets its instance from its connection.
internal class ServiceEntry<in C : Connection, S>(
    val service: ServerService<S>,
    private val provide: (connection: C) -> S
) {

    fun instance(connection: C): S = provide(connection)
}
