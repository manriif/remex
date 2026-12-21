package remex.server

/**
 * Thrown when a server implementation calls a lambda that a program passed, once the session that
 * ran the program ended.
 *
 * A server implementation that stores lambdas turns it into its own failure or default, like a
 * registry of listeners that drops the ones whose session ended:
 *
 * ```kotlin
 * listeners.removeAll { listener ->
 *     try {
 *         listener(note)
 *         false
 *     } catch (_: ExpiredLambdaException) {
 *         true
 *     }
 * }
 * ```
 */
public class ExpiredLambdaException internal constructor() :
    IllegalStateException("The session of this lambda ended")
