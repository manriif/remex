package remex.annotation

/**
 * Marks a parameter of a generated function that takes the adapter of a type argument of a generic
 * service function.
 *
 * A value of a type parameter crosses as plain data, both ways. So the compiler plugin reports the
 * adapter of a type that holds a flow, a flow collector, a callback or a server handle, at any
 * depth.
 */
@RemexGeneratedApi
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class TypeArgumentAdapter
