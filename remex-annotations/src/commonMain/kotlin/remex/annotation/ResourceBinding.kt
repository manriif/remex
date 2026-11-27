package remex.annotation

import kotlin.reflect.KClass

/**
 * Binds a resource marker of a service to the type that the server keeps. A server service lists
 * it in [ServerService.resources].
 *
 * @property resource the resource marker, listed in [Service.resources]
 * @property type the type that the server keeps, which Remex closes once nothing can reach it
 */
@Target
@Retention(BINARY)
public annotation class ResourceBinding(
    val resource: KClass<*>,
    val type: KClass<out AutoCloseable>
)
