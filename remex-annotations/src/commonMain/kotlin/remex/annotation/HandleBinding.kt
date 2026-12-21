package remex.annotation

import kotlin.reflect.KClass

/**
 * Binds a handle marker of a service to the class of the server objects that it stands for. A
 * server service lists it in [ServerService.handles].
 *
 * ```kotlin
 * @ServerService(
 *     NotesService::class,
 *     handles = [HandleBinding(Library::class, FileLibrary::class)]
 * )
 * class NotesServerService(private val files: FileLibrary) {
 *
 *     // fun library(): Library returns the bound class
 *     override fun library(): FileLibrary = files
 * }
 * ```
 *
 * The functions of the server service then take and return [type] where the service names
 * [handle]. Remex never closes a handle.
 *
 * @property handle the handle marker, listed in [Service.handles]
 * @property type the class of the objects on the server
 */
@Target
@Retention(BINARY)
public annotation class HandleBinding(
    val handle: KClass<*>,
    val type: KClass<*>
)
