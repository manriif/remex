package remex.client.program

/**
 * Where a program failed in its source, like a Kotlin stack trace, the innermost frame first.
 *
 * The exception that a failed call throws carries it as a suppressed exception, as does each cause
 * that the program raised. The client records the source lines unless the program is compiled for
 * a release, which the `remex { sourcePositions }` setting can change. A failure outside the
 * instructions of the program, like an internal error, has no frame.
 */
public class ProgramStackTrace internal constructor(
    /**
     * The frames of the program, the innermost first.
     */
    public val frames: List<ProgramFrame>
) : Throwable(frames.joinToString(separator = "\n") { "at $it" })

/**
 * A line of a program, like a frame of a Kotlin stack trace, shown as `function(file:line)`.
 *
 * The function of a program body is the program, named after its `val`. A lambda that runs as a
 * task of its own belongs to the function that writes it.
 */
public data class ProgramFrame(val function: String, val file: String, val line: Int) {

    override fun toString(): String = "$function($file:$line)"
}
