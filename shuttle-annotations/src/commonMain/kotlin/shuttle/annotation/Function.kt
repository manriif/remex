package shuttle.annotation

import kotlin.reflect.KClass

@Target
@Retention(BINARY)
public annotation class Function(
    val name: String,
    val input: KClass<*>,
    val output: KClass<*>,
    val suspend: Boolean = false
)