package remex.annotation

/**
 * Marks a lambda parameter of an [Inline] function that cannot return from the program, like a
 * Kotlin `crossinline` one. Such a lambda runs later or elsewhere, like the transform of a flow
 * or the selector of a comparator.
 *
 * ```kotlin
 * // The lambda runs when the flow is collected
 * @Inline
 * fun Flow<Note>.titled(@Crossinline keep: (Note) -> Boolean): Flow<String>
 * ```
 *
 * In the client service, the scope of such a lambda is `BlockScope<*>`.
 */
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class Crossinline
