package shuttle

// An invocation went over a limit of its server, named like the property of its limits, like
// instructions or stringLength. The invocation failed, its session goes on.
public class LimitExceededException(public val limit: String) :
    IllegalStateException("The invocation went over the $limit limit of the server")
