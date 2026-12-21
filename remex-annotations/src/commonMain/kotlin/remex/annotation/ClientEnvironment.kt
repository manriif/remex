package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks an interface as the client environment of an application, which lists the client
 * services that it uses.
 *
 * The compiler plugin gives the interface a companion that creates the environment. It takes one
 * parameter for each client service of [services]. A client service that can be built without
 * arguments is the default value of its parameter. The builtin services are always part of the
 * environment.
 *
 * ```kotlin
 * @ClientEnvironment(NotesClientService::class)
 * interface AppClientEnvironment
 *
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * @property services the client services of the environment, each annotated with [ClientService]
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ClientEnvironment(vararg val services: KClass<*>)
