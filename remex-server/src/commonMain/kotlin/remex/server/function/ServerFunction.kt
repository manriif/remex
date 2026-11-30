package remex.server.function

import remex.server.adapter.CallArgumentReader
import remex.server.adapter.FunctionResultWriter

/**
 * A service function, or a function of one of its types, as the interpreter calls it.
 * A regular function is called directly, without the cost of a suspend call.
 */
internal sealed interface ServerFunction {

    /**
     * How many of the last inputs the client does not know, which take their defaults.
     */
    val unknownInputs: Int

    class Regular(
        override val unknownInputs: Int = 0,
        val call: (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction

    class Suspend(
        override val unknownInputs: Int = 0,
        val call: suspend (arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) : ServerFunction

    /**
     * Runs its implementation through the blocking call, off the program thread.
     */
    class Blocking(
        override val unknownInputs: Int = 0,
        val call: suspend (
            arguments: CallArgumentReader,
            results: FunctionResultWriter,
            blocking: BlockingCall
        ) -> Unit
    ) : ServerFunction
}

/**
 * A function as its service registers it, once. Each session binds it to its own instance of the
 * service. An alias is the function as an older client knows it, without its last inputs that
 * have defaults.
 */
internal class RegisteredFunction<S>(
    val receiver: String?,
    val name: String,
    val signature: Long,
    val alias: Boolean,
    val bind: (service: S) -> ServerFunction
)
