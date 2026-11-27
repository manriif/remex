package remex.annotation

/**
 * Marks a class as a fault, the model of an error that crosses the wire.
 *
 * A fault extends another fault, up to the builtin `remex.stdlib.Throwable`, as a Kotlin
 * exception extends `Throwable`. A program catches it by its companion, and the parents of a
 * fault catch it too. Client and server services turn faults into Kotlin exceptions and back.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Fault
