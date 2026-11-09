package shuttle.annotation

import kotlin.reflect.KClass

// A lambda of an inline function. The fields of an input model become its parameters.
@Target
@Retention(BINARY)
public annotation class Lambda(
    val name: String,
    val input: KClass<*> = Unit::class,
    val output: KClass<*> = Unit::class
)