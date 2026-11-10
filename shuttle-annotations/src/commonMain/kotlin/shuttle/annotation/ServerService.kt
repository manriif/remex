package shuttle.annotation

import kotlin.reflect.KClass

// The dependencies are the server services implementing the services the service depends on.
// The resources bind each resource of the service to the concrete type the server keeps, the
// handles each handle to the concrete type of the objects it stands for.
@Target(CLASS)
@Retention(BINARY)
public annotation class ServerService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = [],
    val resources: Array<ResourceBinding> = [],
    val handles: Array<HandleBinding> = []
)