package shuttle.annotation

import kotlin.reflect.KClass

// An extension is called on its input, or on the first field of its input model, like
// text.Trim() or value.CoerceIn(min, max). An object input, like Clock.System, is only the
// receiver. A property is read on its receiver, like value.AbsoluteValue.
// An inline function is written by the client service, see Inline.
// A resource is a marker type the server keeps and programs hold, like a database connection.
// Each server service binds it to a concrete type. Shuttle closes it once nothing can reach it,
// and generates its Close().
// A handle is a marker type of an object the server owns, like a file system registry. Programs
// hold it, but it never leaves the server, and Shuttle never closes it.
@Target(CLASS)
@Retention(BINARY)
public annotation class Service(
    val id: String,
    val functions: Array<Function> = [],
    val extensions: Array<Function> = [],
    val properties: Array<Property> = [],
    val inlines: Array<Inline> = [],
    val resources: Array<KClass<*>> = [],
    val composites: Array<Composite> = [],
    val faults: Array<KClass<*>> = [],
    val dependencies: Array<KClass<*>> = [],
    val handles: Array<KClass<*>> = []
)
