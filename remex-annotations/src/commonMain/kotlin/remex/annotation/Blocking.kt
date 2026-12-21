package remex.annotation

/**
 * Marks a server service, or one of its functions, whose functions block the calling thread,
 * like a file read.
 *
 * Remex runs such a function on the blocking dispatcher of the server, so that its program keeps
 * running meanwhile. The annotation of a function wins over the one of its service. A suspend
 * function, or one that returns a flow, chooses its own context as in Kotlin, so it is never
 * blocking.
 *
 * ```kotlin
 * // Every function of the class blocks
 * @ServerService(NotesService::class)
 * @Blocking
 * class NotesServerService(private val store: NoteStore) {
 *
 *     override fun search(query: String): List<Note> = store.search(query)
 *
 *     // Interrupts the thread when its program is cancelled
 *     @Blocking(interruptible = true)
 *     override fun delete(id: Long) {
 *         store.delete(id)
 *     }
 * }
 * ```
 *
 * Cancelling the program waits until the blocking call returns, like Kotlin's `withContext`.
 *
 * @property interruptible whether cancelling the program interrupts the thread of the call, like
 * Kotlin's `runInterruptible`. Only the JVM and Android can interrupt a thread.
 */
@Target(CLASS, FUNCTION)
@Retention(BINARY)
public annotation class Blocking(val interruptible: Boolean = false)
