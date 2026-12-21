package remex.annotation

/**
 * Marks a function-type parameter of a service function as a callback that the client
 * implements.
 *
 * The server calls it back while the service function runs, and each call is a round trip to the
 * client.
 *
 * ```kotlin
 * // Asks the client whether to overwrite each note
 * suspend fun restore(path: String, @ClientCallback overwrite: suspend (String) -> Boolean): Int
 * ```
 *
 * A direct call passes a lambda, like `client.restore("notes.zip") { title -> true }`. A program
 * passes the callback that its input holds, a field of a function type.
 *
 * A suspend callback suspends the service function until the client answers. One that is not
 * suspend blocks a thread while it waits. The server then implements the function as [Blocking],
 * in a source set of JVM and native targets only.
 */
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class ClientCallback
