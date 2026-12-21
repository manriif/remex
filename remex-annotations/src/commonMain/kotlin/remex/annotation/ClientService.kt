package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks a class as the client side of a [service]. A client module writes it once, for all the
 * applications that use the service.
 *
 * ```kotlin
 * @ClientService(NotesService::class)
 * class NotesClientService
 * ```
 *
 * The compiler plugin generates the client API of the service from it: a direct call for each
 * function, like `client.search("kotlin")`, and the functions that programs call, like
 * `Search(query)`.
 *
 * The class is often empty. It implements what runs on the client: the [Inline] functions of
 * the service, and the functions that turn its faults into Kotlin exceptions and back. Its
 * constructor may take arguments, which these implementations can read.
 *
 * @property service the service, annotated with [Service]
 * @property dependencies the client services of the services that [service] depends on
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ClientService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = []
)
