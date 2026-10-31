package shuttle.annotation

import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
public annotation class Service(
    val id: String,
    val functions: Array<Function> = [],
    val faults: Array<KClass<*>> = []
)
