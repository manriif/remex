package shuttle.annotation

import kotlin.reflect.KClass

// A value type a service exposes, like an enum or a duration. It crosses the wire through its
// mapper, an object implementing shuttle.adapter.Mapper.
// Factories create the type, so they output it. They are called on the type's companion, like
// Instant.FromEpochSeconds.
@Target
@Retention(BINARY)
public annotation class Composite(
    val type: KClass<*>,
    val mapper: KClass<*>,
    val factories: Array<Function> = []
)
