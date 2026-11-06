package shuttle.annotation

import kotlin.reflect.KClass

// Binds the marker of a resource to the concrete type the server keeps.
@Target
@Retention(BINARY)
public annotation class ResourceBinding(
    val resource: KClass<*>,
    val type: KClass<out AutoCloseable>
)
