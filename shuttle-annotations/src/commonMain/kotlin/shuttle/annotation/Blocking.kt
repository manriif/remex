package shuttle.annotation

// A server service, or one of its functions, whose functions block the thread calling them.
// Shuttle runs them on the blocking dispatcher of the server, so their program keeps running
// meanwhile. A suspend function chooses its own context, like in Kotlin.
@Target(CLASS, FUNCTION)
@Retention(BINARY)
public annotation class Blocking
