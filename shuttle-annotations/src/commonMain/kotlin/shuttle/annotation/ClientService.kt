package shuttle.annotation

import kotlin.reflect.KClass

// The dependencies are the client services implementing the services the service depends on.
@Target(CLASS)
@Retention(BINARY)
public annotation class ClientService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = []
)