package shuttle.server

import kotlin.time.Duration

// What a remote server lets one session use. An invocation over a limit fails, and its caller
// gets a LimitExceededException naming it. A session installing more programs than allowed
// closes.
public class ServerLimits(
    // Programs a session installs.
    public val programs: Int = 256,
    // Invocations a session runs at once.
    public val invocations: Int = 64,
    // Instructions an invocation runs. Each flow element it exchanges with the client gives them
    // back, so a long subscription goes on while a runaway loop stops.
    public val instructions: Long = 10_000_000,
    // Lambdas and tasks running one inside another.
    public val depth: Int = 64,
    // Elements of a collection a program builds, or bytes of a byte array.
    public val collectionSize: Int = 1_000_000,
    // Characters of a string a program builds.
    public val stringLength: Int = 10_000_000,
    // Elements a flow runs ahead of its collection.
    public val flowBuffer: Int = 4096,
    // How long an invocation runs. Without end by default.
    public val timeout: Duration = Duration.INFINITE
) {

    internal companion object {

        // The limits of a local server: none.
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
