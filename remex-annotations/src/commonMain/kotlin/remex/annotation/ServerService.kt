package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks a class as the server side of a [service], which implements its functions.
 *
 * The compiler plugin gives the class the interfaces to implement: one for the functions of the
 * service, and one for the members of each of its markers. A server function takes the receiver
 * of its declaration as its first parameter, named `receiver`. A flow function returns its flow,
 * which the server collects for the caller.
 *
 * @property service the service, annotated with [Service]
 * @property dependencies the server services of the services that [service] depends on
 * @property resources the bindings of the resources of the service
 * @property handles the bindings of the handles of the service
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ServerService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = [],
    val resources: Array<ResourceBinding> = [],
    val handles: Array<HandleBinding> = []
)
