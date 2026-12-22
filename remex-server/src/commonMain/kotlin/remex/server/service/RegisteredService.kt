package remex.server.service

import remex.server.composite.RegisteredComposite
import remex.server.fault.FaultBinding
import remex.server.fault.RegisteredFault
import remex.server.function.RegisteredFunction

/**
 * A service implementation, as the handshake and the calls see it, registered once. Each session
 * binds its functions and its concrete faults to its own instance.
 * The handshake matches functions by receiver, name and signature, and faults by name and model,
 * in any order. Composites are found by their key, and so are the cases of the enums and sealed
 * hierarchies and the fields of the models that the service crosses. The dependencies are the ids
 * of the services whose faults a function of the service may raise too.
 */
internal class RegisteredService<S>(
    val id: String,
    val functions: List<RegisteredFunction<S>>,
    val faults: List<RegisteredFault<*>>,
    val bindings: List<FaultBinding<*, S>>,
    val composites: Map<Long, RegisteredComposite>,
    val cases: Map<Long, RegisteredCases>,
    val models: Map<Long, RegisteredModel>,
    val dependencies: List<String>
) {

    /**
     * By signature, which holds the receiver, the name and the wire types of a function. An alias
     * stands for a signature that no function declares, the first one when several do.
     */
    val functionsByKey: Map<Long, RegisteredFunction<S>> = buildMap {
        functions.filter { !it.alias }.forEach { function ->
            require(put(function.signature, function) == null) {
                "Service $id declares the function ${function.name} twice"
            }
        }

        functions.filter { it.alias }.forEach { function ->
            val _ = getOrPut(function.signature) { function }
        }
    }

    /**
     * By signature, which holds the name and the model of a fault.
     */
    val faultsBySignature: Map<Long, RegisteredFault<*>> = buildMap {
        faults.forEach { fault ->
            require(put(fault.signature, fault) == null) {
                "Service $id declares the fault ${fault.name} twice"
            }
        }
    }
}

/**
 * A service of an environment, with how a session gets its instance from the metadata of its
 * connection.
 */
internal class EnvironmentService<in M, S>(
    val service: RegisteredService<S>,
    private val provide: (metadata: M) -> S
) {

    fun instance(metadata: M): S = provide(metadata)
}
