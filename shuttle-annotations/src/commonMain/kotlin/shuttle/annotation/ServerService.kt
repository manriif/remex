package shuttle.annotation

import kotlin.reflect.KClass

@Target(CLASS)
@Retention(BINARY)
public annotation class ServerService(val service: KClass<*>)