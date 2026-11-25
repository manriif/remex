package shuttle

// A program called Abort with its exit code. The invocation failed, its session goes on.
public class ProgramAbortedException(public val exitCode: Int) :
    IllegalStateException("The program aborted with exit code $exitCode")
