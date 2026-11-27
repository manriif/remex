package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks an interface as the server environment of an application, which lists the server
 * services that it offers.
 *
 * The compiler plugin gives the interface a companion that creates the environment. It takes one
 * parameter for each server service of [services]: a function that gives the instance of the
 * service for the connection of a session. A server service that can be built without arguments
 * has a default value, a single instance that every session shares. The builtin services are
 * always part of the environment.
 *
 * ```
 * @ServerEnvironment(NotesServerService::class)
 * interface AppServerEnvironment
 *
 * val server = RemexServer.local(AppServerEnvironment(), transport)
 * ```
 *
 * @property services the server services of the environment, each annotated with [ServerService]
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ServerEnvironment(vararg val services: KClass<*>)
