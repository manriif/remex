package remex.client.program

/**
 * Where a program raised a throwable, in the source that wrote it, innermost frame first. The
 * throwable a failed invocation throws carries it as a suppressed exception, as does each of its
 * causes the program raised, when the program was compiled with source positions.
 */
public class ProgramStackTrace internal constructor(
    /**
     * The frames of the program, the innermost first.
     */
    public val frames: List<ProgramFrame>
) : Throwable(frames.joinToString(separator = "\n") { "at $it" })

/**
 * A line of a program, like a frame of a Kotlin stack trace. The function of a program body is the
 * program, a lambda running as a task of its own belongs to the function writing it.
 */
public data class ProgramFrame(val function: String, val file: String, val line: Int) {

    override fun toString(): String = "$function($file:$line)"
}
