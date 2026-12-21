package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks a class as the server side of a [service], which implements its functions.
 *
 * The class names no supertype. The compiler plugin gives it the interfaces to implement: one
 * for the functions of the service, and one for the members of each of its markers. So each
 * function is an `override`, and a missing one does not compile.
 *
 * ```kotlin
 * @ServerService(
 *     NotesService::class,
 *     resources = [ResourceBinding(Notebook::class, FileNotebook::class)]
 * )
 * class NotesServerService(private val store: NoteStore) {
 *
 *     override fun search(query: String): List<Note> = store.search(query)
 *
 *     // fun open(name: String): Notebook returns the bound class
 *     override fun open(name: String): FileNotebook = store.open(name)
 *
 *     // A member of the marker Notebook takes it first, as `receiver`
 *     override fun add(receiver: FileNotebook, title: String): Note = receiver.add(title)
 * }
 * ```
 *
 * A server function takes the receiver of its declaration as its first parameter, named
 * `receiver`. A function that returns a `Flow` returns its flow, which the server collects for
 * the caller.
 *
 * @property service the service, annotated with [Service]
 * @property dependencies the server services of the services that [service] depends on
 * @property resources the bindings of the resources of the service
 * @property handles the bindings of the handles of the service
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ServerService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = [],
    val resources: Array<ResourceBinding> = [],
    val handles: Array<HandleBinding> = []
)
