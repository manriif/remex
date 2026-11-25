package shuttle.server.function

import shuttle.server.adapter.CallArgumentReader
import shuttle.server.adapter.FunctionResultWriter

// A service function, or a function of one of its types, as the interpreter calls it.
// A regular function is called directly, without the cost of a suspend call.
internal sealed interface ServerFunction {

    class Regular(
        val call: (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction

    class Suspend(
        val call: suspend (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction

    // Runs its implementation through the blocking call, off the program thread.
    class Blocking(
        val call: suspend (
            arguments: CallArgumentReader,
            results: FunctionResultWriter,
            blocking: BlockingCall
        ) -> Unit
    ) : ServerFunction
}

// A function as its service registers it, once. Each session binds it to its own instance of the
// service.
internal class ServiceFunction<S>(
    val receiver: String?,
    val name: String,
    val signature: Long,
    val bind: (service: S) -> ServerFunction
)
