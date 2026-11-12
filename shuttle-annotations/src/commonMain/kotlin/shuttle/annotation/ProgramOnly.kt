package shuttle.annotation

// A function or property of the service body, or a member of a marker, that only programs call.
// The client gets no direct call for it. On a service or a marker, it applies to all their
// members, the markers of the service included.
@Target(CLASS, FUNCTION, PROPERTY)
@Retention(BINARY)
public annotation class ProgramOnly
