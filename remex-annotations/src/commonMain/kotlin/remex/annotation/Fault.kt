package remex.annotation

/**
 * Marks a class as a fault: the data of an error that crosses from a server to its clients. A
 * service lists its faults in [Service.faults].
 *
 * A fault extends another fault, up to the builtin `remex.stdlib.Throwable`, as a Kotlin
 * exception extends `Throwable`. The faults of the common Kotlin exceptions are in the package
 * `remex.stdlib`.
 *
 * ```kotlin
 * import remex.stdlib.NoSuchElementException
 *
 * @Fault
 * class NoteNotFound(val id: Long) : NoSuchElementException("No note $id")
 * ```
 *
 * A fault is not a Kotlin exception. The compiler plugin gives the service a `Faults` interface
 * with two functions per fault, which its client and server services implement. One recognizes
 * the fault in a Kotlin exception, the other builds the exception back:
 *
 * ```kotlin
 * override fun noteNotFound(throwable: Throwable): NoteNotFound? =
 *     (throwable as? NoteNotFoundException)?.let { NoteNotFound(it.id) }
 *
 * override fun noteNotFound(model: NoteNotFound, cause: Throwable?): NoteNotFoundException =
 *     NoteNotFoundException(model.id)
 * ```
 *
 * A program catches a fault by its name, like `Catch(NoteNotFound) { ... }`, and the parents of
 * a fault catch it too.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Fault
