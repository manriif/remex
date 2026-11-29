package remex

/**
 * Thrown when a program calls `Abort`. The invocation fails, and its session goes on.
 *
 * @property exitCode the exit code that the program gave to `Abort`
 */
public class ProgramAbortedException(public val exitCode: Int) :
    IllegalStateException("The program aborted with exit code $exitCode")
