package shuttle.annotation

import kotlin.reflect.KClass

@Target(CLASS)
@Retention(BINARY)
public annotation class ClientEnvironment(vararg val services: KClass<*>)