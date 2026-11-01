package shuttle.server.function

import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.ResultWriter
import shuttle.utils.closeable.CloseableScope

internal class ServerFunctionRegistrarImpl(
    private val serviceId: String,
    private val functions: MutableList<ServerFunction>,
    private val scope: CloseableScope
) : ServerFunctionRegistrar {

    private fun add(function: ServerFunction) = scope.notClosed({ "Registrar is closed" }) {
        require(functions.none { it.name == function.name && it.signature == function.signature }) {
            "Service $serviceId declares the function ${function.name} twice"
        }

        functions += function
    }

    override fun create(
        name: String,
        signature: Long,
        call: (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    ) {
        add(ServerFunction.Regular(name, signature, call))
    }

    override fun create(
        name: String,
        signature: Long,
        call: suspend (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    ) {
        add(ServerFunction.Suspend(name, signature, call))
    }
}