package shuttle.annotation

import kotlin.reflect.KClass

// A value type a service exposes, like an enum or a duration. It crosses the wire through its
// mapper, an object implementing shuttle.adapter.Mapper.
@Target
@Retention(BINARY)
public annotation class Composite(
    val type: KClass<*>,
    val mapper: KClass<*>
)
