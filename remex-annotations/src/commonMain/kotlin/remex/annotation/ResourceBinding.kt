package remex.annotation

import kotlin.reflect.KClass

/**
 * Binds a resource marker of a service to the class of the objects that the server keeps. A
 * server service lists it in [ServerService.resources].
 *
 * ```kotlin
 * // The object behind the marker Notebook
 * class FileNotebook(val name: String) : AutoCloseable {
 *
 *     override fun close() {
 *         // Called by Remex once nothing holds the notebook
 *     }
 * }
 *
 * @ServerService(
 *     NotesService::class,
 *     resources = [ResourceBinding(Notebook::class, FileNotebook::class)]
 * )
 * class NotesServerService
 * ```
 *
 * The functions of the server service then take and return [type] where the service names
 * [resource].
 *
 * The class closes one of two ways. It is an `AutoCloseable`, as above. Or it is a
 * `remex.server.SuspendCloseable`, when its close suspends. Any other class is refused when the
 * server service compiles.
 *
 * @property resource the resource marker, listed in [Service.resources]
 * @property type the class that the server keeps, which Remex closes once nothing can reach it
 */
@Target
@Retention(BINARY)
public annotation class ResourceBinding(
    val resource: KClass<*>,
    val type: KClass<*>
)
