package shuttle.annotation

// A lambda of the program DSL whose body runs as another task, like the body of Launch or a server
// lambda. A body that is not suspending never suspends, like a server lambda that is not suspend.
// The compiler checks what such a body uses from the code around it.
@ShuttleGeneratedApi
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class TaskBody(val suspending: Boolean = true)
