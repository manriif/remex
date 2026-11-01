package shuttle.annotation

import kotlin.reflect.KClass

@Target(CLASS)
@Retention(BINARY)
public annotation class Service(
    val id: String,
    val functions: Array<Function> = [],
    val faults: Array<KClass<*>> = []
)
