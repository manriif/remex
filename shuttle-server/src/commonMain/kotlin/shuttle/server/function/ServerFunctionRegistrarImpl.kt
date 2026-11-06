package shuttle.server.function

import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.utils.closeable.CloseableScope

internal class ServerFunctionRegistrarImpl(
    private val serviceId: String,
    private val functions: MutableList<ServerFunction>,
    private val scope: CloseableScope
) : ServerFunctionRegistrar {

    private fun add(function: ServerFunction) = scope.notClosed({ "Registrar is closed" }) {
        val duplicate = functions.any { other ->
            other.receiver == function.receiver &&
                    other.name == function.name &&
                    other.signature == function.signature
        }

        require(!duplicate) {
            "Service $serviceId declares the function ${function.name} twice"
        }

        functions += function
    }

    override fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: (arguments: FunctionArgumentReader, results: FunctionResultWriter) -> Unit
    ) {
        add(ServerFunction.Regular(receiver, name, signature, call))
    }

    override fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (arguments: FunctionArgumentReader, results: FunctionResultWriter) -> Unit
    ) {
        add(ServerFunction.Suspend(receiver, name, signature, call))
    }
}