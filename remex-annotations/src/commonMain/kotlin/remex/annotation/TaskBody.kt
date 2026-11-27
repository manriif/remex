package remex.annotation

/**
 * Marks a lambda of the program DSL whose body runs as another task, like the body of `Launch` or
 * a server lambda. The compiler plugin checks what such a body uses from the code around it.
 *
 * @property suspending whether the body may suspend. The body of a server lambda that is not
 * suspend never suspends.
 */
@RemexGeneratedApi
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class TaskBody(val suspending: Boolean = true)
