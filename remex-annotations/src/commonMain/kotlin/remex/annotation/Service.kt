package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks an interface as a service, an API that a server offers and that clients call, directly or
 * from programs.
 *
 * The functions and properties of the interface body are the API, declared as in Kotlin.
 * Programs call them with capitalized names:
 *
 * - An extension is called on its receiver, like `text.Trim()`.
 * - A function of an object is called on it, like `Clock.System.Now()`.
 * - A function of the companion of a composite creates the composite, like
 *   `Duration.Parse(text)`.
 * - An operator is used like its Kotlin operator.
 * - A function that returns a `Flow` is a flow function. The server emits its elements.
 * - An [Inline] function is written by the client service.
 *
 * ### Resources and handles
 *
 * A resource is a marker type of an object that the server keeps and programs hold, like a
 * database connection. Each server service binds it to a concrete type with a
 * [ResourceBinding]. Remex closes the object once nothing can reach it, and generates the
 * `Close()` of the marker.
 *
 * A handle is a marker type of an object that the server owns, like a registry of files. Programs
 * hold it, but it never leaves the server, and Remex never closes it. Each server service binds it
 * with a [HandleBinding].
 *
 * The members of a resource or a handle marker are called on it, like extensions.
 *
 * @property id the identifier that clients and servers match the service by. Changing it makes
 * another service.
 * @property faults the faults that the functions of the service may raise, each annotated with
 * [Fault], and their parents unless they are builtin
 * @property dependencies the services whose composites, resources and handles the API uses
 * @property composites the value types that the API exposes
 * @property resources the resource markers of the service
 * @property handles the handle markers of the service
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Service(
    val id: String,
    val faults: Array<KClass<*>> = [],
    val dependencies: Array<KClass<*>> = [],
    val composites: Array<Composite> = [],
    val resources: Array<KClass<*>> = [],
    val handles: Array<KClass<*>> = []
)
