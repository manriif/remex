package remex.annotation

/**
 * Marks a function or property of a service body, or a member of a marker, that only programs
 * call. The client gets no direct call for it.
 *
 * ```kotlin
 * // Programs call Touch(id). The client has no touch function.
 * @ProgramOnly
 * fun touch(id: Long)
 * ```
 *
 * On a service or a marker, it applies to all their members, the markers of the service
 * included. A resource marker also keeps the members that it inherits from a handle marker for
 * programs.
 */
@Target(CLASS, FUNCTION, PROPERTY)
@Retention(BINARY)
public annotation class ProgramOnly
