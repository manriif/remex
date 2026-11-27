package remex.annotation

/**
 * Marks a function or property of a service body, or a member of a marker, that only programs
 * call. The client gets no direct call for it.
 *
 * On a service or a marker, it applies to all their members, the markers of the service
 * included.
 */
@Target(CLASS, FUNCTION, PROPERTY)
@Retention(BINARY)
public annotation class ProgramOnly
