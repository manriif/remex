package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks an interface as a service: what a server offers, and what its clients call, directly or
 * from programs.
 *
 * The functions and the properties of the interface body are the service, declared as in Kotlin.
 * A class marked [ServerService] implements them on the server, and a class marked
 * [ClientService] gives them to the client.
 *
 * ```kotlin
 * @Service(id = "app.Notes")
 * interface NotesService {
 *
 *     fun search(query: String, limit: Int = 20): List<Note>
 *
 *     suspend fun sync(): Int
 *
 *     // A flow function: the server emits its elements
 *     fun changes(): Flow<Note>
 *
 *     var title: String
 * }
 * ```
 *
 * A client calls a member in two ways. A direct call is a suspend function of the client, like
 * `client.search("kotlin")`, which takes one round trip. A program calls the member with a
 * capitalized name, like `Search(query)`, among its other statements:
 *
 * - An extension is called on its receiver, like `text.Trim()`.
 * - A function of an object is called on it, like `Clock.System.Now()`.
 * - A function of the companion of a composite creates the composite, like
 *   `Duration.Parse(text)`.
 * - An operator is used like its Kotlin operator.
 * - A property is read and set like a Kotlin property, like `Title`.
 * - An [Inline] function is written by the client service.
 *
 * ### Resources and handles
 *
 * A resource is a marker interface for an object that the server keeps for a client, like a
 * database connection. Each server service binds it to a concrete type with a
 * [ResourceBinding]. Remex closes the object once nothing can reach it, and gives programs the
 * `Close()` of the marker.
 *
 * A handle is a marker interface for an object that the server owns, like a registry of files.
 * Programs hold it, but it never leaves the server, and Remex never closes it. Each server
 * service binds it with a [HandleBinding].
 *
 * The members of a resource or a handle marker are called on it, like extensions.
 *
 * ```kotlin
 * interface Notebook {
 *
 *     fun add(title: String): Note
 * }
 *
 * @Service(id = "app.Notes", resources = [Notebook::class])
 * interface NotesService {
 *
 *     fun open(name: String): Notebook
 * }
 * ```
 *
 * @property id the identifier that clients and servers match the service by. Two services never
 * share one, and changing it makes another service.
 * @property faults the faults that the functions of the service may raise, each annotated with
 * [Fault], and their parents unless they are builtin
 * @property dependencies the services whose composites, resources and handles the service uses,
 * and whose faults its functions may raise
 * @property composites the value types that the service uses, each with its mapper
 * @property resources the resource markers of the service
 * @property handles the handle markers of the service
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Service(
    val id: String,
    val faults: Array<KClass<*>> = [],
    val dependencies: Array<KClass<*>> = [],
    val composites: Array<Composite> = [],
    val resources: Array<KClass<*>> = [],
    val handles: Array<KClass<*>> = []
)
