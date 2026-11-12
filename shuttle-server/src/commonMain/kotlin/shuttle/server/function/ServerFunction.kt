package shuttle.server.function

import shuttle.server.adapter.CallArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.service.ServiceComponent

// A service function, or a function of one of its types, as the interpreter calls it.
// A regular function is called directly, without the cost of a suspend call.
internal sealed class ServerFunction(
    val receiver: String?,
    override val name: String,
    override val signature: Long
): ServiceComponent {

    class Regular(
        receiver: String?,
        name: String,
        signature: Long,
        val call: (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction(receiver, name, signature)

    class Suspend(
        receiver: String?,
        name: String,
        signature: Long,
        val call: suspend (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction(receiver, name, signature)

    // Runs its implementation through the blocking call, off the program thread.
    class Blocking(
        receiver: String?,
        name: String,
        signature: Long,
        val call: suspend (
            arguments: CallArgumentReader,
            results: FunctionResultWriter,
            blocking: BlockingCall
        ) -> Unit
    ) : ServerFunction(receiver, name, signature)
}
