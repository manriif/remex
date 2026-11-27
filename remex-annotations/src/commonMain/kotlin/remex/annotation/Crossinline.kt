package remex.annotation

/**
 * Marks a lambda parameter of an [Inline] function that cannot return from the program, like a
 * Kotlin `crossinline` one. Such a lambda runs later or elsewhere, like the transform of a flow
 * or the selector of a comparator.
 */
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class Crossinline
