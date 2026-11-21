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

    val functionsByKey: Map<FunctionKey, ServiceFunction<S>> = functions.associateBy {
        FunctionKey(it.receiver, it.name, it.signature)
    }

    init {
        check(functionsByKey.size == functions.size) {
            "Service $id declares two functions with the same receiver, name and signature"
        }
    }
}

// What identifies a function in its service, like a Kotlin signature.
internal data class FunctionKey(val receiver: String?, val name: String, val signature: Long)

// A service of an environment, with how a session gets its instance from its connection.
internal class ServiceEntry<in C : Connection, S>(
    val service: ServerService<S>,
    private val provide: (connection: C) -> S
) {

    fun instance(connection: C): S = provide(connection)
}
