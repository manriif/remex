package remex.annotation

/**
 * Marks a function-type parameter of a service function as a callback that the client
 * implements.
 *
 * The server calls it back while the service function runs, and each call is a round trip to the
 * client. A direct call passes a lambda. A program passes the callback that its input holds.
 *
 * A suspend callback suspends the service function until the client answers. One that is not
 * suspend blocks a thread while it waits. The server then implements the function as [Blocking],
 * in a source set of JVM and native targets only.
 */
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class ClientCallback
