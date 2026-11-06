package shuttle.annotation

import kotlin.reflect.KClass

// An extension property, read on its receiver. Like in Kotlin, it takes nothing else.
@Target
@Retention(BINARY)
public annotation class Property(
    val name: String,
    val receiver: KClass<*>,
    val output: KClass<*>
)
