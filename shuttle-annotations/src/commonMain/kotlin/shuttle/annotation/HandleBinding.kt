package shuttle.annotation

import kotlin.reflect.KClass

// Binds the marker of a handle to the concrete type of the objects it stands for.
@Target
@Retention(BINARY)
public annotation class HandleBinding(
    val handle: KClass<*>,
    val type: KClass<*>
)
