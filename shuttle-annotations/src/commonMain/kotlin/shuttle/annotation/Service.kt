package shuttle.annotation

import kotlin.reflect.KClass

// The functions and properties of the service body are its API, declared like Kotlin ones.
// An extension is called on its receiver, like text.Trim(), and a function on an object, like
// Clock.System.Now(), is called on it. A function on a composite's companion creates the
// composite, like Duration.Parse(text). An operator is used like its Kotlin operator. A flow
// function returns a Flow, which the server emits into a FlowCollector it takes last.
// An inline function is written by the client service, see Inline.
// A resource is a marker type the server keeps and programs hold, like a database connection.
// Each server service binds it to a concrete type. Shuttle closes it once nothing can reach it,
// and generates its Close().
// A handle is a marker type of an object the server owns, like a file system registry. Programs
// hold it, but it never leaves the server, and Shuttle never closes it.
// The members of a resource or handle marker are called on it, like its extensions.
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
