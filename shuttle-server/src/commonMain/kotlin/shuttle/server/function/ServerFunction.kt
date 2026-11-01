package shuttle.server.function

import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.ResultWriter
import shuttle.server.service.ServiceComponent

// A service function, as the interpreter calls it.
// A regular function is called directly, without the cost of a suspend call.
internal sealed class ServerFunction(
    override val name: String,
    override val signature: Long
): ServiceComponent {

    class Regular(
        name: String,
        signature: Long,
        val call: (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    ) : ServerFunction(name, signature)

    class Suspend(
        name: String,
        signature: Long,
        val call: suspend (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    ) : ServerFunction(name, signature)
}
