package remex.server.function

import remex.adapter.LeafReader
import remex.adapter.LeafWriter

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
        val call: (arguments: LeafReader, results: LeafWriter) -> Unit
    ) : ServerFunction

    class Suspend(
        override val unknownInputs: Int = 0,
        val call: suspend (arguments: LeafReader, results: LeafWriter) -> Unit
    ) : ServerFunction

    /**
     * Runs its implementation through the blocking call, off the program thread.
     */
    class Blocking(
        override val unknownInputs: Int = 0,
        val call: suspend (
            arguments: LeafReader,
            results: LeafWriter,
            blocking: BlockingCall
        ) -> Unit
    ) : ServerFunction
}
