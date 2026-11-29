package remex

/**
 * Thrown when an invocation goes over a limit of its server. The invocation fails, and its
 * session goes on.
 *
 * @property limit the name of the exceeded limit, as the server limits call it, like
 * `instructions` or `stringLength`
 */
public class LimitExceededException(public val limit: String) :
    IllegalStateException("The invocation went over the $limit limit of the server")
