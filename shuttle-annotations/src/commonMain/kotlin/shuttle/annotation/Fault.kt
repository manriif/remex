package shuttle.annotation

import kotlin.reflect.KClass

@Target
@Retention(AnnotationRetention.BINARY)
public annotation class Fault(
    val id: String,
    val model: KClass<*>
)
