package shuttle.annotation

// A function of the program DSL that suspends, like Delay or a suspend service function. A task
// body that is not suspending cannot call it.
@ShuttleGeneratedApi
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Suspending
