package shuttle.annotation

import kotlin.reflect.KClass

@Target(CLASS)
@Retention(BINARY)
public annotation class ClientService(val service: KClass<*>)