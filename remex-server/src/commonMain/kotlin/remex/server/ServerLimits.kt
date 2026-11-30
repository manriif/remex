package remex.server

import remex.LimitExceededException
import kotlin.time.Duration

/**
 * The limits that a remote server sets on each session.
 *
 * An invocation that goes over a limit fails, and its caller gets a [LimitExceededException] that
 * names it. A session that installs more programs than allowed closes.
 */
public class ServerLimits(
    /**
     * How many programs a session installs.
     */
    public val programs: Int = 256,

    /**
     * How many invocations a session runs at once.
     */
    public val invocations: Int = 64,

    /**
     * How many instructions an invocation runs. Each flow element that it exchanges with the
     * client gives them back, so a long subscription goes on while a runaway loop stops.
     */
    public val instructions: Long = 10_000_000,

    /**
     * How many lambdas and tasks run one inside another.
     */
    public val depth: Int = 64,

    /**
     * How many elements a collection that a program builds holds, or bytes a byte array holds.
     */
    public val collectionSize: Int = 1_000_000,

    /**
     * How many characters a string that a program builds holds.
     */
    public val stringLength: Int = 10_000_000,

    /**
     * How many elements a flow runs ahead of its collection.
     */
    public val flowBuffer: Int = 4096,

    /**
     * How long an invocation runs, without end by default.
     */
    public val timeout: Duration = Duration.INFINITE
) {

    internal companion object {

        /**
         * The limits of a local server: none.
         */
        val Unlimited = ServerLimits(
            programs = Int.MAX_VALUE,
            invocations = Int.MAX_VALUE,
            instructions = Long.MAX_VALUE,
            depth = Int.MAX_VALUE,
            collectionSize = Int.MAX_VALUE,
            stringLength = Int.MAX_VALUE,
            flowBuffer = Int.MAX_VALUE
        )
    }
}
