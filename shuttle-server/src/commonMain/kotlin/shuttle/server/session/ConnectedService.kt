package shuttle.server.session

import shuttle.codec.Encoder
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.server.service.ServerService

// A service as one client numbers it: functions and faults sit at the client's indexes.
internal class ConnectedService(
    val service: ServerService,
    val functions: List<ServerFunction>,
    val faults: List<ServerFault<*>>
) {

    // The first fault that fits the throwable, like catch clauses.
    fun fault(throwable: Throwable, namespace: Short): FaultMatch<*>? =
        faults.withIndex().firstNotNullOfOrNull { (index, fault) ->
            fault.match(throwable, namespace, index.toShort())
        }
}

///////////////////////////////////////////////////////////////////////////
// Faults
///////////////////////////////////////////////////////////////////////////

// A fault with the data deconstructed from a throwable.
internal class FaultMatch<Model : Any>(
    private val namespace: Short,
    private val identifier: Short,
    private val fault: ServerFault<Model>,
    private val model: Model
) {

    fun encode(scope: Encoder.Scope) {
        scope.encodeShort(namespace)
        scope.encodeShort(identifier)
        fault.write(model, EncoderResultWriter(scope))
    }
}

private fun <Model : Any> ServerFault<Model>.match(
    throwable: Throwable,
    namespace: Short,
    identifier: Short
): FaultMatch<Model>? = deconstruct(throwable)?.let { model ->
    FaultMatch(namespace, identifier, this, model)
}
