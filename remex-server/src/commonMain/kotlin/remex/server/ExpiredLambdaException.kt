package remex.server

/**
 * Thrown when a server implementation calls a lambda that a program passed, once the session that
 * ran the program ended.
 *
 * A server implementation that stores lambdas turns it into its own failure or default.
 */
public class ExpiredLambdaException internal constructor() :
    IllegalStateException("The session of this lambda ended")
