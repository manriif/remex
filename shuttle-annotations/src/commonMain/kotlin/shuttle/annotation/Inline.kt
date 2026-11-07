package shuttle.annotation

import kotlin.reflect.KClass

// A function the client service writes with the program DSL, never sent to the server.
// Its input and the fields of an input model become parameters, then its lambdas follow.
// An extension is called on its input, or on the first field of its input model.
@Target
@Retention(BINARY)
public annotation class Inline(
    val name: String,
    val input: KClass<*>,
    val output: KClass<*>,
    val lambdas: Array<Lambda> = [],
    val extension: Boolean = false
)

// A lambda of an inline function. The fields of an input model become its parameters.
@Target
@Retention(BINARY)
public annotation class Lambda(
    val name: String,
    val input: KClass<*> = Unit::class,
    val output: KClass<*> = Unit::class
)
