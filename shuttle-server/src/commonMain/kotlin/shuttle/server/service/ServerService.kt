package shuttle.server.service

import shuttle.server.composite.ServerComposite
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction

// A service implementation, as the handshake and the calls see it.
// The handshake matches functions by receiver, name and signature, in any order. Faults keep
// their declaration order, which the handshake checks. Composites are found by their key.
internal class ServerService(
    val id: String,
    val functions: List<ServerFunction>,
    val faults: List<ServerFault<*>>,
    val composites: Map<Long, ServerComposite>
) {

    val functionsByKey: Map<FunctionKey, ServerFunction> = functions.associateBy {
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
