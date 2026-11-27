package remex.annotation

import kotlin.reflect.KClass

/**
 * Binds a handle marker of a service to the type of the server objects that it stands for. A
 * server service lists it in [ServerService.handles].
 *
 * @property handle the handle marker, listed in [Service.handles]
 * @property type the type of the objects on the server
 */
@Target
@Retention(BINARY)
public annotation class HandleBinding(
    val handle: KClass<*>,
    val type: KClass<*>
)
